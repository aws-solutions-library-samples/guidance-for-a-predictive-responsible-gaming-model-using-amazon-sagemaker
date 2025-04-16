package com.aws;

import java.util.List;

public class Constants {

    static final String S3_BUCKET_NAME = "responsible-gaming-ml-s3-bucket";
    static final String SAGEMAKER_CIDR_BLOCK = "10.1.0.0/16";
    static final String FLOW_LOG_CLOUD_WATCH = "FlowLogCloudWatch";
    static final String SAGEMAKER_PUBLIC_1 = "sagemaker-public-1";
    static final String SAGEMAKER_PRIVATE_1 = "sagemaker-private-1";
    static final String JUPYTER_LAB = "JupyterLab";
    static final String SAGE_MAKER_EXECUTION_ROLE = "SageMakerExecutionRole";
    static final String SAGEMAKER_AMAZONAWS_COM = "sagemaker.amazonaws.com";
    static final String AMAZON_SAGE_MAKER_FULL_ACCESS = "AmazonSageMakerFullAccess";
    static final List<String> S_3_PERMISSIONS_LIST = List.of("s3:GetObject", "s3:GetObjectVersion", "s3:GetBucketVersioning",
            "s3:GetObjectVersionAcl", "s3:GetBucketLocation", "s3:AbortMultipartUpload",
            "s3:ListBucket", "s3:ListAllMyBuckets",
            "s3:PutObject", "s3:PutObjectRetention", "s3:DescribeJob",
            "s3-object-lambda:GetObject", "s3-object-lambda:GetObjectAcl", "s3-object-lambda:GetObjectVersion",
            "s3-object-lambda:GetObjectVersionAcl", "s3-object-lambda:GetObjectRetention",
            "s3-object-lambda:PutObject", "s3-object-lambda:PutObjectRetention", "s3-object-lambda:PutObjectLegalHold",
            "s3-object-lambda:PutObjectTagging",
            "s3-object-lambda:ListBucket", "s3-object-lambda:ListBucketVersions");
    static final String S_3_ENDPOINT = "S3Endpoint";
    static final String INSTANCE_TYPE = "ml.t3.medium";
    static final String SAGE_MAKER_VPC = "SageMakerVPC";
    static final String SAGE_MAKER_DOMAIN = "SageMakerDomain";
    static final String RESPONSIBLE_GAMING_DOMAIN = "responsible-gaming-domain";
    static final String AUTH_MODE = "IAM";
    static final String DEFAULT_USER_PROFILE = "DefaultUserProfile";
    static final String RESPONSIBLE_GAMING_DEFAULT_USER = "responsible-gaming-default-user";
    static final String STARTUP_SCRIPT = "#!/bin/bash\n" +
            "mkdir -p /home/sagemaker-user/notebooks\n" +
            "aws s3 cp s3://%s/notebooks/ /home/sagemaker-user/notebooks/ --recursive\n" +
            "chown -R sagemaker-user:users /home/sagemaker-user/notebooks/";

    static final String NOTEBOOK_TEMPLATE_FILE_PATH = "./src/main/resources/responsible_gaming_notebook_template.ipynb";
    static final String NOTEBOOK_FILE_PATH = "responsible_gaming_notebook.ipynb";

    static final String JUPYTER_LIFECYCLE_CONFIG = "jupyter-lifecycle-config";
    static final String DEPLOY_RAW_DATA = "DeployRawData";
    static final String DEPLOY_NOTEBOOK = "DeployNotebook";
    static final String RAW_DATA_PATH = "raw_data";
    static final String NOTEBOOKS_PATH = "notebooks";
    static final String DEFAULT_SPACE = "default-space";

    static final String NOTEBOOKS_FOLDER_PATH = "notebooks/";
    static final String RAW_DATA_FOLDER_PATH = "raw_data/";
    static final String BUCKET_NAME_PLACEHOLDER = "$BUCKET";

    static final String AWS_SOLUTIONS_L_1 = "AwsSolutions-L1";
    static final String AWS_SOLUTIONS_L_1_REASON = "BucketDeployment uses built-in Lambda function from CDK. Runtime version is managed by CDK.";
    static final String AWS_SOLUTIONS_IAM_5 = "AwsSolutions-IAM5";
    static final String AWS_SOLUTIONS_IAM_4 = "AwsSolutions-IAM4";
    static final String AWS_SOLUTIONS_IAM_5_REASON = "Suppressing this action, since it is being used only by cdk to upload the data to the S3 bucket";
    static final String AWS_SOLUTIONS_IAM_4_REASON = "Suppressing this action, since it is being used only by cdk to upload the data to the S3 bucket";
    static final String CUSTOM_SAGE_MAKER_POLICY = "CustomSageMakerPolicy";
    static final String SAGE_MAKER_SECURITY_GROUP_ID = "SageMakerSecurityGroup";
    static final String SAGE_MAKER_SECURITY_GROUP_NAME = "sageMakerSecurityGroup";
    static final String SECURITY_GROUP_FOR_SAGE_MAKER_DOMAIN = "Security group for SageMaker Domain";

    static final String SAGE_MAKER_NFS_INGRESS = "SageMakerNFSIngress";
    static final String TCP = "tcp";
    static final String ALLOW_NFS_TRAFFIC_FOR_SAGE_MAKER_STUDIO = "Allow NFS traffic for SageMaker Studio";
    static final String ALLOW_INTERNAL_VPC_TRAFFIC = "Allow internal VPC traffic";
    static final String ALLOW_ACCESS_TO_VPC_ENDPOINTS = "Allow access to VPC endpoints";
    static final String ALLOW_DNS_TCP = "Allow DNS (TCP)";
    static final String ACCESS_LOGS_BUCKET = "AccessLogsBucket";
    static final String PRIVATE = "Private";


    enum NetworkAccessType {
        PUBLIC_ONLY("PublicInternetOnly"),
        VPC_ONLY("VpcOnly");

        private final String networkAccessType;

        NetworkAccessType(String networkAccessType) {
            this.networkAccessType = networkAccessType;
        }

        public String getNetworkAccessType() {
            return networkAccessType;
        }
    }
}
