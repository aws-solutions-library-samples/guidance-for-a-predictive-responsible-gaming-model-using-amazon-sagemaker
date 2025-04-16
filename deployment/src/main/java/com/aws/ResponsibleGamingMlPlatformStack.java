package com.aws;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.jetbrains.annotations.NotNull;
import software.amazon.awscdk.RemovalPolicy;
import software.amazon.awscdk.Stack;
import software.amazon.awscdk.StackProps;
import software.amazon.awscdk.services.ec2.*;
import software.amazon.awscdk.services.iam.*;
import software.amazon.awscdk.services.s3.Bucket;
import software.amazon.awscdk.services.s3.BucketEncryption;
import software.amazon.awscdk.services.s3.ObjectOwnership;
import software.amazon.awscdk.services.s3.deployment.BucketDeployment;
import software.amazon.awscdk.services.s3.deployment.Source;
import software.amazon.awscdk.services.sagemaker.CfnDomain;
import software.amazon.awscdk.services.sagemaker.CfnSpace;
import software.amazon.awscdk.services.sagemaker.CfnStudioLifecycleConfig;
import software.amazon.awscdk.services.sagemaker.CfnUserProfile;
import software.constructs.Construct;

import java.net.URL;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static com.aws.Constants.*;
import static com.aws.Utils.*;

public class ResponsibleGamingMlPlatformStack extends Stack {

    private static final Logger logger = LogManager.getLogger(ResponsibleGamingMlPlatformStack.class);

    public ResponsibleGamingMlPlatformStack(final Construct scope, final String id) {
        this(scope, id, null);
    }

    public ResponsibleGamingMlPlatformStack(final Construct scope, final String id, final StackProps props) {
        super(scope, id, props);

        String s3BucketName = new StringBuilder(S3_BUCKET_NAME)
                .append('-')
                .append(generateRandomSuffix(4))
                .toString();

        replaceInFile(NOTEBOOK_TEMPLATE_FILE_PATH,
                NOTEBOOK_FILE_PATH, s3BucketName);

        Bucket bucket = createS3BucketWIthData(s3BucketName);
        Vpc vpc = createSageMakerVPC();
        Role sagemakerRole = createSageMakerRole(bucket);

        createSageMakerPolicy(sagemakerRole, Stack.of(this).getRegion(), Stack.of(this).getAccount());

        CfnStudioLifecycleConfig jupyterLifecycleConfig = CfnStudioLifecycleConfig.Builder.create(this, JUPYTER_LIFECYCLE_CONFIG)
                .studioLifecycleConfigName(JUPYTER_LIFECYCLE_CONFIG)
                .studioLifecycleConfigAppType(JUPYTER_LAB)
                .studioLifecycleConfigContent(encodeBase64(String.format(STARTUP_SCRIPT, s3BucketName)))
                .build();

        SecurityGroup sagemakerSecurityGroup = createSecurityGroup(vpc);
        CfnDomain sagemakerDomain = createCfnDomain(jupyterLifecycleConfig, sagemakerRole, vpc, sagemakerSecurityGroup);

        CfnUserProfile.ResourceSpecProperty resourceSpecProperty = CfnUserProfile.ResourceSpecProperty.builder()
                .lifecycleConfigArn(jupyterLifecycleConfig.getAttrStudioLifecycleConfigArn())
                .build();

        CfnUserProfile.JupyterLabAppSettingsProperty jupyterLabAppSettingsProperty = CfnUserProfile.JupyterLabAppSettingsProperty.builder()
                .defaultResourceSpec(resourceSpecProperty)
                .lifecycleConfigArns(List.of(jupyterLifecycleConfig.getAttrStudioLifecycleConfigArn()))
                .build();

        CfnUserProfile userProfile = CfnUserProfile.Builder.create(this, DEFAULT_USER_PROFILE)
                .domainId(sagemakerDomain.getAttrDomainId())
                .userProfileName(RESPONSIBLE_GAMING_DEFAULT_USER)
                .userSettings(CfnUserProfile.UserSettingsProperty.builder()
                        .jupyterLabAppSettings(jupyterLabAppSettingsProperty)
                        .executionRole(sagemakerRole.getRoleArn())
                        .build())
                .build();

        createSpace(jupyterLifecycleConfig, sagemakerDomain, userProfile);

    }

    @NotNull
    private CfnDomain createCfnDomain(CfnStudioLifecycleConfig jupyterLifecycleConfig, Role sagemakerRole, Vpc vpc, SecurityGroup sagemakerSecurityGroup) {

        CfnDomain.JupyterLabAppSettingsProperty jupyterLabAppSettings = CfnDomain.JupyterLabAppSettingsProperty.builder()
                .lifecycleConfigArns(List.of(jupyterLifecycleConfig.getAttrStudioLifecycleConfigArn()))
                .build();


        CfnDomain.DefaultSpaceSettingsProperty defaultSpaceSettingsProperty = CfnDomain.DefaultSpaceSettingsProperty.builder()
                .executionRole(sagemakerRole.getRoleArn())
                .jupyterLabAppSettings(jupyterLabAppSettings)
                .securityGroups(List.of(sagemakerSecurityGroup.getSecurityGroupId()))
                .build();


        CfnDomain sagemakerDomain = CfnDomain.Builder.create(this, SAGE_MAKER_DOMAIN)
                .authMode(AUTH_MODE)
                .defaultUserSettings(createUserSettingsProperty(sagemakerRole, sagemakerSecurityGroup))
                .domainName(RESPONSIBLE_GAMING_DOMAIN)
                .vpcId(vpc.getVpcId())
                //.subnetIds(vpc.getPublicSubnets().stream()
                .subnetIds(vpc.getPrivateSubnets().stream()
                        .map(ISubnet::getSubnetId)
                        .toList())
                //.appNetworkAccessType(NetworkAccessType.PUBLIC_ONLY.getNetworkAccessType())
                .appNetworkAccessType(NetworkAccessType.VPC_ONLY.getNetworkAccessType())
                .defaultSpaceSettings(defaultSpaceSettingsProperty)
                .domainSettings(CfnDomain.DomainSettingsProperty.builder().securityGroupIds(List.of(sagemakerSecurityGroup.getSecurityGroupId())).build())
                .build();

        sagemakerDomain.applyRemovalPolicy(RemovalPolicy.DESTROY);
        return sagemakerDomain;
    }

    @NotNull
    private SecurityGroup createSecurityGroup(Vpc vpc) {
        SecurityGroup sagemakerSecurityGroup = SecurityGroup.Builder.create(this, SAGE_MAKER_SECURITY_GROUP_ID)
                .vpc(vpc)
                .securityGroupName(SAGE_MAKER_SECURITY_GROUP_NAME)
                .description(SECURITY_GROUP_FOR_SAGE_MAKER_DOMAIN)
                .allowAllOutbound(Boolean.TRUE)  // Modify this based on your security requirements
                .build();

        // Add inbound rules as needed
        sagemakerSecurityGroup.addIngressRule(
                Peer.ipv4(vpc.getVpcCidrBlock()),
                Port.allTraffic(),
                ALLOW_INTERNAL_VPC_TRAFFIC);

        sagemakerSecurityGroup.addIngressRule(Peer.anyIpv4(), Port.tcp(443));
        sagemakerSecurityGroup.addIngressRule(Peer.anyIpv4(), Port.tcp(2049));

//        sagemakerSecurityGroup.addIngressRule(
//                Peer.securityGroupId(sagemakerSecurityGroup.getSecurityGroupId()),
//                Port.tcpRange(8192, 65535),
//                "Allow NFS traffic for SageMaker Studio");

        CfnSecurityGroupIngress.Builder.create(this, SAGE_MAKER_NFS_INGRESS)
                .groupId(sagemakerSecurityGroup.getSecurityGroupId())
                .sourceSecurityGroupId(sagemakerSecurityGroup.getSecurityGroupId())
                .fromPort(8192)
                .toPort(65535)
                .ipProtocol(TCP)
                .description(ALLOW_NFS_TRAFFIC_FOR_SAGE_MAKER_STUDIO)
                .build();
//
//        sagemakerSecurityGroup.addEgressRule(
//                Peer.securityGroupId(sagemakerSecurityGroup.getSecurityGroupId()),
//                Port.tcpRange(8192, 65535),
//                "Allow NFS traffic for SageMaker Studio");

        sagemakerSecurityGroup.addEgressRule(
                Peer.ipv4(vpc.getVpcCidrBlock()),
                Port.tcp(443),
                ALLOW_ACCESS_TO_VPC_ENDPOINTS);

        sagemakerSecurityGroup.addEgressRule(
                Peer.anyIpv4(),
                Port.tcp(53),
                ALLOW_DNS_TCP);

        return sagemakerSecurityGroup;
    }

    @NotNull
    private static CfnDomain.UserSettingsProperty createUserSettingsProperty(Role sagemakerRole, SecurityGroup securityGroup) {
        logger.debug("Creating a user settings property for SageMaker");
        CfnDomain.JupyterLabAppSettingsProperty defaultJupyterLabAppSettings = CfnDomain.JupyterLabAppSettingsProperty.builder().build();
        CfnDomain.UserSettingsProperty userSettings = CfnDomain.UserSettingsProperty.builder()
                .executionRole(sagemakerRole.getRoleArn())
                .securityGroups(List.of((securityGroup.getSecurityGroupId())))
                .jupyterLabAppSettings(defaultJupyterLabAppSettings)
                .build();
        return userSettings;
    }

    @NotNull
    private Role createSageMakerRole(Bucket bucket) {
        logger.debug("Creating a role for SageMaker to access S3 bucket with the relevant data");
        Role sagemakerRole = Role.Builder.create(this, SAGE_MAKER_EXECUTION_ROLE)
                .assumedBy(new ServicePrincipal(SAGEMAKER_AMAZONAWS_COM))
                .build();

        sagemakerRole.addToPolicy(PolicyStatement.Builder.create()
                .effect(Effect.ALLOW)
                .actions(S_3_PERMISSIONS_LIST)
                .resources(List.of(bucket.getBucketArn(), bucket.arnForObjects(NOTEBOOKS_FOLDER_PATH + NOTEBOOK_FILE_PATH),
                        bucket.arnForObjects(RAW_DATA_FOLDER_PATH + "*"),
                        bucket.arnForObjects(RAW_DATA_FOLDER_PATH + "train/train.csv"),
                        bucket.arnForObjects(RAW_DATA_FOLDER_PATH + "validation/validation.csv")))
                .build());

        addSuppressionForDataUploadToS3Bucket(sagemakerRole.getNode(), "Responsible-Gaming-ML-Platform-Stack/SageMakerExecutionRole/DefaultPolicy");
        return sagemakerRole;
    }

    @NotNull
    private Vpc createSageMakerVPC() {
        final SubnetConfiguration publicSubnetConfiguration = createSubnetConfiguration(SAGEMAKER_PUBLIC_1, 20, Boolean.FALSE);
        final SubnetConfiguration privateSubnetConfiguration = createSubnetConfiguration(SAGEMAKER_PRIVATE_1, 24, Boolean.TRUE);
        Vpc vpc = createVPC(publicSubnetConfiguration, privateSubnetConfiguration);
        logger.debug("Adding a GateWay endpoint");
        vpc.addGatewayEndpoint(S_3_ENDPOINT, GatewayVpcEndpointOptions.builder()
                .service(GatewayVpcEndpointAwsService.S3)
                .build());

        vpc.addInterfaceEndpoint("SageMakerAPI", InterfaceVpcEndpointOptions.builder().service(InterfaceVpcEndpointAwsService.SAGEMAKER_API).build());
        vpc.addInterfaceEndpoint("SageMakerRuntime", InterfaceVpcEndpointOptions.builder().service(InterfaceVpcEndpointAwsService.SAGEMAKER_RUNTIME).build());
        vpc.addInterfaceEndpoint("SageMakerNotebook", InterfaceVpcEndpointOptions.builder().service(InterfaceVpcEndpointAwsService.SAGEMAKER_NOTEBOOK).build());

        vpc.applyRemovalPolicy(RemovalPolicy.DESTROY);
        return vpc;
    }

    @NotNull
    private Bucket createS3BucketWIthData(String s3BucketName) {
        logger.debug("Creating S3 bucket and uploading data files and notebook");

        Bucket accessLogsBucket = Bucket.Builder.create(this, ACCESS_LOGS_BUCKET)
                .versioned(Boolean.TRUE)
                .enforceSsl(Boolean.TRUE)
                .encryption(BucketEncryption.KMS_MANAGED)
                .objectOwnership(ObjectOwnership.BUCKET_OWNER_ENFORCED)
                .build();

        Bucket bucket = Bucket.Builder.create(this, s3BucketName)
                .versioned(Boolean.TRUE)
                .bucketName(s3BucketName)
                .enforceSsl(Boolean.TRUE)
                .encryption(BucketEncryption.KMS_MANAGED)
                .serverAccessLogsBucket(accessLogsBucket)
                .serverAccessLogsPrefix("logs/")
                .build();

        URL rawData = ResponsibleGamingMlPlatformStack.class.getClassLoader().getResource(RAW_DATA_PATH);
        BucketDeployment.Builder.create(this, DEPLOY_RAW_DATA)
                .sources(List.of(Source.asset(rawData.getPath())))
                .destinationBucket(bucket)
                .destinationKeyPrefix(RAW_DATA_PATH)
                .build();


        URL notebooks = ResponsibleGamingMlPlatformStack.class.getClassLoader().getResource(NOTEBOOKS_PATH);
        BucketDeployment.Builder.create(this, DEPLOY_NOTEBOOK)
                .sources(List.of(Source.asset(notebooks.getPath())))
                .destinationBucket(bucket)
                .destinationKeyPrefix(NOTEBOOKS_PATH)
                .build();

        addSuppressionForDataUploadToS3Bucket(this.getNode(), "Responsible-Gaming-ML-Platform-Stack/Custom::CDKBucketDeployment");
        return bucket;
    }

    private void createSpace(CfnStudioLifecycleConfig jupyterLifecycleConfig/*, CfnStudioLifecycleConfig codeEditorLifecycleConfig*/,
                             CfnDomain sagemakerDomain, CfnUserProfile userProfile) {
        logger.debug("Creating SageMaker Space");
        CfnSpace.SpaceJupyterLabAppSettingsProperty spaceJupyterLabAppSettingsProperty = CfnSpace.SpaceJupyterLabAppSettingsProperty.builder()
                .defaultResourceSpec(CfnSpace.ResourceSpecProperty.builder()
                        .instanceType(INSTANCE_TYPE)
                        .lifecycleConfigArn(jupyterLifecycleConfig.getAttrStudioLifecycleConfigArn())
                        .build())
                .build();

        CfnSpace space = CfnSpace.Builder.create(this, DEFAULT_SPACE)
                .domainId(sagemakerDomain.getAttrDomainId())
                .spaceName(DEFAULT_SPACE)
                .spaceSharingSettings(CfnSpace.SpaceSharingSettingsProperty.builder().sharingType(PRIVATE).build())
                .ownershipSettings(CfnSpace.OwnershipSettingsProperty.builder().ownerUserProfileName(userProfile.getUserProfileName()).build())
                .spaceSettings(CfnSpace.SpaceSettingsProperty.builder()
                        .jupyterLabAppSettings(spaceJupyterLabAppSettingsProperty)
                        .appType(JUPYTER_LAB)
                        .build())
                .build();

        space.applyRemovalPolicy(RemovalPolicy.DESTROY);
        space.addDependsOn(userProfile);
    }

    private Vpc createVPC(SubnetConfiguration publicSubnet, SubnetConfiguration privateSubnet) {
        Map<String, FlowLogOptions> flowLog = new HashMap<>();
        flowLog.put(FLOW_LOG_CLOUD_WATCH, FlowLogOptions.builder()
                .trafficType(FlowLogTrafficType.REJECT)
                .maxAggregationInterval(FlowLogMaxAggregationInterval.ONE_MINUTE)
                .build());
        return Vpc.Builder.create(this, SAGE_MAKER_VPC)
                .ipAddresses(IpAddresses.cidr(SAGEMAKER_CIDR_BLOCK))
                .vpcName(SAGE_MAKER_VPC)
                .flowLogs(flowLog)
                .maxAzs(2)
                .natGateways(1)
                .subnetConfiguration(List.of(publicSubnet, privateSubnet))
                .build();
    }

    private Vpc createVPC(SubnetConfiguration publicSubnet) {
        logger.debug("Creating SageMaker VPC");
        Map<String, FlowLogOptions> flowLog = new HashMap<>();
        flowLog.put(FLOW_LOG_CLOUD_WATCH, FlowLogOptions.builder()
                .trafficType(FlowLogTrafficType.REJECT)
                .maxAggregationInterval(FlowLogMaxAggregationInterval.ONE_MINUTE)
                .build());
        return Vpc.Builder.create(this, SAGE_MAKER_VPC)
                .ipAddresses(IpAddresses.cidr(SAGEMAKER_CIDR_BLOCK))
                .vpcName(SAGE_MAKER_VPC)
                .flowLogs(flowLog)
                .maxAzs(2)
                //.availabilityZones(Arrays.asList(this.region + REGION_AZA, this.region + REGION_AZB, this.region + REGION_AZC))
                //.natGateways(1)
                .subnetConfiguration(List.of(publicSubnet))
                .build();
    }

    private SubnetConfiguration createSubnetConfiguration(final String subnetName, Number cidrMask, Boolean privateSubnet) {
        logger.debug("Creating SubnetConfiguration for SageMaker VPC");
        return SubnetConfiguration.builder()
                .cidrMask(cidrMask)
                .name(subnetName)
                .subnetType(privateSubnet ? SubnetType.PRIVATE_WITH_EGRESS : SubnetType.PUBLIC)
                .build();
    }

    private void createSageMakerPolicy(Role sageMakerRole, String region, String account) {

        // Create the custom policy for S3 access
        PolicyStatement s3PolicyStatement = PolicyStatement.Builder.create()
                .effect(Effect.ALLOW)
                .actions(Constants.S_3_PERMISSIONS_LIST)
                .resources(List.of(
                        String.format("arn:aws:sagemaker:::%s", Constants.S3_BUCKET_NAME),
                        String.format("arn:aws:sagemaker:::%s/*", Constants.S3_BUCKET_NAME)
                ))
                .build();

        // Create the custom policy for SageMaker access
        PolicyStatement sageMakerPolicyStatement = PolicyStatement.Builder.create()
                .effect(Effect.ALLOW)
                .actions(List.of(
                        "sagemaker:CreateDomain",
                        "sagemaker:CreateUserProfile",
                        "sagemaker:CreateApp",
                        "sagemaker:DeleteApp",
                        "sagemaker:DescribeApp",
                        "sagemaker:ListApps",
                        "sagemaker:ListSpaces",
                        "sagemaker:CreateSpace",
                        "sagemaker:DescribeSpace",
                        "sagemaker:UpdateDomain",
                        "sagemaker:CreatePresignedDomainUrl",
                        "sagemaker:DescribeDomain",
                        "sagemaker:DescribeUserProfile",
                        //
                        "sagemaker:CreateTrainingJob",
                        "sagemaker:CreateCluster",
                        "sagemaker:UpdateCluster",
                        "sagemaker:DescribeTrainingPlan",
                        "sagemaker:CreatePresignedDomainUrl",
                        "sagemaker:ListDomains",
                        "sagemaker:ListUserProfiles",
                        "sagemaker:UpdateSpace",
                        "sagemaker:AddTags"
                ))
                .resources(List.of(
                        String.format("arn:aws:sagemaker:%s:%s:domain/*", region, account),
                        String.format("arn:aws:sagemaker:%s:%s:user-profile/*", region, account),
                        String.format("arn:aws:sagemaker:%s:%s:space/*", region, account),
                        String.format("arn:aws:sagemaker:%s:%s:app/*", region, account)
                ))
                .build();

        // Create policy for VPC access (needed for SageMaker in VPC)
        PolicyStatement vpcPolicyStatement = PolicyStatement.Builder.create()
                .effect(Effect.ALLOW)
                .actions(List.of("ec2:CreateNetworkInterface",
                        "ec2:CreateNetworkInterfacePermission",
                        "ec2:DeleteNetworkInterface",
                        "ec2:DeleteNetworkInterfacePermission",
                        "ec2:DescribeNetworkInterfaces",
                        "ec2:DescribeVpcs",
                        "ec2:DescribeDhcpOptions",
                        "ec2:DescribeSubnets",
                        "ec2:DescribeSecurityGroups"))
                .resources(List.of("*"))  // VPC permissions typically require * resource
                .build();

        PolicyStatement trainingJobPolicyStatement = PolicyStatement.Builder.create()
                .effect(Effect.ALLOW)
                .actions(List.of("sagemaker:AddTags",
                        "sagemaker:ListTags",
                        "sagemaker:CreateTrainingJob",
                        "sagemaker:DescribeTrainingJob"))
                .resources(List.of(String.format("arn:aws:sagemaker:%s:%s:training-job/*", region, account)))
                .build();

        PolicyStatement allowPassRoleStatement = PolicyStatement.Builder.create()
                .effect(Effect.ALLOW)
                .actions(List.of("iam:PassRole"))
                .resources(List.of(String.format("arn:aws:iam::%s:role/*", account)))
                .build();

        PolicyStatement trainingPlanPolicyStatement = PolicyStatement.Builder.create()
                .effect(Effect.ALLOW)
                .actions(List.of("sagemaker:CreateTrainingJob",
                        "sagemaker:CreateCluster",
                        "sagemaker:UpdateCluster",
                        "sagemaker:DescribeTrainingPlan",
                        "sagemaker:DescribeTrainingJob",
                        "sagemaker:CreateModel",
                        "sagemaker:DescribeModel",
                        "sagemaker:CreateEndpoint",
                        "sagemaker:CreateEndpointConfig",
                        "sagemaker:DescribeEndpoint",
                        "sagemaker:DescribeEndpointConfig"))
                .resources(List.of(String.format("arn:aws:sagemaker:%s:%s:training-plan/*", region, account)))
                .build();

        PolicyStatement otherActionsPolicyStatement = PolicyStatement.Builder.create()
                .effect(Effect.ALLOW)
                .actions(List.of("logs:CreateLogDelivery",
                        "logs:CreateLogGroup",
                        "logs:CreateLogStream",
                        "logs:DeleteLogDelivery",
                        "logs:Describe*",
                        "logs:GetLogDelivery",
                        "logs:GetLogEvents",
                        "logs:ListLogDeliveries",
                        "logs:PutLogEvents",
                        "logs:PutResourcePolicy",
                        "logs:UpdateLogDelivery"))
                .resources(List.of(String.format("arn:aws:logs:%s:%s:log-group:*", region, account),
                        String.format("arn:aws:logs:%s:%s:log-group:/aws/sagemaker/TrainingJobs:log-stream", region, account)))
                .build();

        PolicyStatement modelPolicyStatement = PolicyStatement.Builder.create()
                .effect(Effect.ALLOW)
                .actions(List.of("sagemaker:AddTags",
                        "sagemaker:CreateModel",
                        "sagemaker:DescribeModel"))
                .resources(List.of(String.format("arn:aws:sagemaker:%s:%s:model/*", region, account)))
                .build();

        PolicyStatement endpointConfigPolicyStatement = PolicyStatement.Builder.create()
                .effect(Effect.ALLOW)
                .actions(List.of("sagemaker:AddTags",
                        "sagemaker:CreateEndpointConfig",
                        "sagemaker:DescribeEndpointConfig",
                        "sagemaker:DeleteEndpointConfig",
                        "sagemaker:CreateEndpoint"))
                .resources(List.of(String.format("arn:aws:sagemaker:%s:%s:endpoint-config/*", region, account)))
                .build();

        PolicyStatement endpointPolicyStatement = PolicyStatement.Builder.create()
                .effect(Effect.ALLOW)
                .actions(List.of("sagemaker:AddTags",
                        "sagemaker:CreateEndpoint",
                        "sagemaker:DescribeEndpoint",
                        "sagemaker:InvokeEndpoint",
                        "sagemaker:DeleteEndpoint"))
                .resources(List.of(String.format("arn:aws:sagemaker:%s:%s:endpoint/*", region, account)))
                .build();

        PolicyStatement hyperParameterTuningPolicyStatement = PolicyStatement.Builder.create()
                .effect(Effect.ALLOW)
                .actions(List.of("sagemaker:AddTags",
                        "sagemaker:CreateHyperParameterTuningJob",
                        "sagemaker:DescribeHyperParameterTuningJob"))
                .resources(List.of(String.format("arn:aws:sagemaker:%s:%s:hyper-parameter-tuning-job/*", region, account)))
                .build();

        // Create the custom policy
        Policy customPolicy = Policy.Builder.create(this, CUSTOM_SAGE_MAKER_POLICY)
                .statements(List.of(s3PolicyStatement, sageMakerPolicyStatement, vpcPolicyStatement, trainingJobPolicyStatement,
                        allowPassRoleStatement, trainingPlanPolicyStatement, modelPolicyStatement, endpointConfigPolicyStatement,
                        endpointPolicyStatement, hyperParameterTuningPolicyStatement, otherActionsPolicyStatement))
                .roles(List.of(sageMakerRole))
                .build();

        addSuppressionForDataUploadToS3Bucket(this.getNode(), "Responsible-Gaming-ML-Platform-Stack/CustomSageMakerPolicy");

    }
}
