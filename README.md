# Guidance for a Predictive Responsible Gaming Model Using Amazon SageMaker

## Table of Contents

1. [Overview](#overview)
    - [Cost](#cost)
2. [Prerequisites](#prerequisites)
    - [Operating System](#operating-system)
    - [Python Requirements](#python-requirements)
    - [Third-Party Tools](#third-party-tools)
    - [AWS CDK Bootstrap](#aws-cdk-bootstrap)
3. [Deployment Steps](#deployment-steps)
4. [Deployment Validation](#deployment-validation)
5. [Data Preparation](#data-preparation)
6. [Running the Guidance](#running-the-guidance)
7. [Next Steps](#next-steps)
8. [Cleanup](#cleanup)

***Optional***

10. [Notices](#notices)
11. [Authors](#authors)

## Overview

This project provides complete infrastructure for training and deploying a machine learning model for predicting problematic gambling behavior. It uses It allows the user to create an Amazon SageMaker Domain with custom JupyterLab environments and necessary AWS resources for ML workloads. It is a Maven based project, so you can open this project with any Maven compatible Java IDE to build and run.

The reference architecture of the guidance is shown below:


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

You are responsible for the cost of the AWS services used while running this Guidance. As of April 2024, the cost for running this Guidance with the default settings in the US East (N. Virginia) is approximately $10.50 per month for training the model.

We recommend creating a [Budget](https://docs.aws.amazon.com/cost-management/latest/userguide/budgets-managing-costs.html) through [AWS Cost Explorer](https://aws.amazon.com/aws-cost-management/aws-cost-explorer/) to help manage costs. Prices are subject to change. For full details, refer to the pricing webpage for each AWS service used in this Guidance.

### Sample Cost Table

The following table provides a sample cost breakdown for deploying this Guidance with the default parameters in the US East (N. Virginia) Region for one month.

| AWS service      | Dimensions                                                       | Cost [USD] |
|------------------|------------------------------------------------------------------|------------|
| Amazon S3        | 1 GB per month, 1000 PUT request and 1000 GET requests per month | $ 0.03     |
| Amazon SageMaker | 1 user, 8 hours per day and 10 training jobs per month           | $ 10.46    |

## Prerequisites

### Operating System

With the exception of the Python data preparation, these deployment instructions are OS agnostic since it is an AWS Cloud Development Kit (AWS CDK) Java-based project. As soon as you have installed the required tools, you should be able to deploy the project

### Python Requirements

- Python 3.7 or later
- pip (Python package installer)

Ensure Python is installed and added to your system PATH
   ```bash
   python --version  # Verify Python installation
   ```
   
### Third-Party Tools

This is an AWS CDK project, so in order to build it, and deploy the resources the following tools are needed:
- Java 17 or later
- Apache Maven 3.8.6 or later
- CDK 2.177 or later
- npm 11.3.0 or later
- aws CLI 2.23.9 or later


### AWS CDK Bootstrap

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
3. Install Python dependencies:
   ```bash
   cd deployment/src/main/resources/synthetic_data
   pip install -r requirements.txt
   ```
4. Install project dependencies:
   ```bash
   mvn clean package #compile and run
   ```
5. Get the synthesized CloudFormation template
   ```bash
   cdk synth
   ```
6. Deploy the stack to your default AWS account and region
   ```bash
   cdk deploy
   ```
7. Other Useful commands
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

## Data Preparation

Before training the model, you'll need to prepare the training data through the following steps:

### 1. Download Source Data
Download the following datasets from [The Transparency Project](http://www.thetransparencyproject.org/download_index.php) study "Behavioral Characteristics of Internet Gamblers Who Trigger Corporate Responsible Gambling Interventions":
- Raw Dataset 1 - Demographics
- Raw Dataset 2 - Daily Aggregates

Save both files to the `deployment/src/main/resources/synthetic_data` directory.

### 2. Generate Synthetic Wager Data
Create synthetic individual bet data from the daily aggregates using the `generate_bets.py` script:

```bash
cd deployment/src/main/resources/synthetic_data
python generate_bets.py raw_dataset_II synthetic_output
```
### 3. Create Training Dataset
Combine the demographic data, daily aggregates, and synthetic wagers to create the final training dataset:
```bash
python analyze_betting_stats.py raw_dataset_II demographics_data synthetic_wager_data betting_statistics
```
###4. Upload to S3
Upload the generated training dataset to your S3 bucket:
```bash
aws s3 cp betting_statistics s3://your-bucket-name/training-data/
```
Note: Replace `your-bucket-name` with your actual S3 bucket name where the model training data will be stored.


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
