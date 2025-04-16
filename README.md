# Guidance for A machine learning platform built on AWS SageMaker for responsible gaming predictions


## Table of Contents

1. [Overview](#overview)
    - [Cost](#cost)
2. [Prerequisites](#prerequisites)
    - [Operating System](#operating-system)
3. [Deployment Steps](#deployment-steps)
4. [Deployment Validation](#deployment-validation)
5. [Running the Guidance](#running-the-guidance)
6. [Next Steps](#next-steps)
7. [Cleanup](#cleanup)

***Optional***

10. [Notices](#notices)
11. [Authors](#authors)

## Overview

This platform provides a complete infrastructure for deploying machine learning models focused on responsible gaming. It leverages AWS SageMaker Domain with custom JupyterLab environments and necessary AWS resources for ML workloads.
It is a Maven based project, so you can open this project with any Maven compatible Java IDE to build and run.

The architecture of the guidance if the following:

![Alt text](assets/resp_gaming.png)

### Architecture
The platform includes:
- SageMaker Domain with custom configurations
- Dedicated VPC for ML workloads
- S3 bucket for data storage
- Custom IAM roles and permissions
- JupyterLab environment with lifecycle configurations

### Technical Components
- **AWS SageMaker Domain**: Configured with custom JupyterLab settings
- **Jupyter Notebook** Notebook with feature engineering, training and inference steps
- **VPC Configuration**: Dedicated VPC with public subnets
- **Storage**: S3 bucket for storing ML datasets and notebooks
- **Security**: Custom IAM roles with specific permissions for SageMaker execution
- **Environment**: Custom lifecycle configurations for JupyterLab startup

### Cost

You are responsible for the cost of the AWS services used while running this Guidance. As of April 2024, the cost for running this Guidance with the default settings in the US East (N. Virginia) is approximately $10.5 per month for training the model.

We recommend creating a [Budget](https://docs.aws.amazon.com/cost-management/latest/userguide/budgets-managing-costs.html) through [AWS Cost Explorer](https://aws.amazon.com/aws-cost-management/aws-cost-explorer/) to help manage costs. Prices are subject to change. For full details, refer to the pricing webpage for each AWS service used in this Guidance.

### Sample Cost Table

The following table provides a sample cost breakdown for deploying this Guidance with the default parameters in the US East (N. Virginia) Region for one month.

| AWS service      | Dimensions                                                       | Cost [USD] |
|------------------|------------------------------------------------------------------|------------|
| Amazon S3        | 1 GB per month, 1000 PUT request and 1000 GET requests per month | $ 0.03     |
| Amazon SageMaker | 1 user, 8 hours per day and 10 training jobs per month           | $ 10.46    |

## Prerequisites

### Operating System

These deployment instructions are OS agnostic since it is a cdk java-based project. As soon as you have installed the required tools, you should be able to deploy the project


### Third-party tools

This is a cdk project, so in order to build it, and deploy the resources the following tools are needed:
- Java 17 or later
- Apache Maven 3.8.6 or later
- CDK 2.177 or later
- npm 11.3.0 or later
- aws CLI 2.23.9 or later


### aws cdk bootstrap

This Guidance uses aws-cdk. If you are using aws-cdk for first time, please perform the  bootstrapping process described [here](https://docs.aws.amazon.com/cdk/v2/guide/bootstrapping-env.html)

## Deployment Steps

1. Clone the repository
   ```bash
   git clone <github_repo_url>
   ```
2. cd to the repo folder 
   ```bash
   cd <repo-name>
   ```
3. Install dependencies:
   ```bash
   mvn clean package #compile and run
   ```
4. Get the synthesized CloudFormation template
   ```bash
   cdk synth
   ```
5. Deploy the stack to your default AWS account and region
   ```bash
   cdk deploy
   ```
6. Other Useful commands
   ```bash
   cdk ls       #list all stacks in the app
   cdk diff     #compare deployed stack with current state
 
**Example:**

1. Clone the repo using command ```git clone xxxxxxxxxx```
2. cd to the repo folder ```cd <repo-name>```
3. Install packages in requirements using command ```pip install requirement.txt```
4. Edit content of **file-name** and replace **s3-bucket** with the bucket name in your account.
5. Run this command to deploy the stack ```cdk deploy``` 
6. Capture the domain name created by running this CLI command ```aws apigateway ............```


## Deployment Validation

* Open CloudFormation console and verify the status of the template with the name starting with xxxxxx.
* If deployment is successful, you should see an active SageMaker Domain with the name starting with <xxxxx> in        the SageMaker AI console.
*  Run the following CLI command to validate the deployment: ```aws cloudformation describe xxxxxxxxxxxxx```


## Running the Guidance

As soon as the cdk code has been deployed on AWS, navigate to the SageMaker AI console. Select the responsible gaming domain and start the Jupyter notebook already deployed there. The notebook has the instructions step by step to train the model and deploy different inference endpoints serverless or provisioned to test it with your test data.


## Next Steps

Steps that you can do to extend this Guidance:
1. You can use your own data to train the model
2. Build a CI/CD Pipeline to train the model, monitor it and fine tune it
3. Build batch or real-time inference endpoints to invoke the mode according to your specific use case


## Cleanup

In order to clean up the resources created do the following steps

- Empty the data of the created S3 buckets and delete them manually
- Delete the EFS service attached to the SageMaker AI domain
- Delete the SageMaker AI domain
- Delete the CloudFormation stack


## Notices

*Customers are responsible for making their own independent assessment of the information in this Guidance. This Guidance: (a) is for informational purposes only, (b) represents AWS current product offerings and practices, which are subject to change without notice, and (c) does not create any commitments or assurances from AWS and its affiliates, suppliers or licensors. AWS products or services are provided “as is” without warranties, representations, or conditions of any kind, whether express or implied. AWS responsibilities and liabilities to its customers are controlled by AWS agreements, and this Guidance is not part of, nor does it modify, any agreement between AWS and its customers.*


## Authors

- Mike Reaves <mreaves@amazon.com>
- Konstantina Mavrodimitraki <kmavrodi@amazon.com>
- Dimitrios Papageorgiou <dpapageo@mazon.com>
