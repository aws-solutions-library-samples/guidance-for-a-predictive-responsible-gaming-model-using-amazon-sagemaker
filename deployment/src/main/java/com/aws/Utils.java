package com.aws;

import io.github.cdklabs.cdknag.NagPackSuppression;
import io.github.cdklabs.cdknag.NagSuppressions;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import software.constructs.IConstruct;
import software.constructs.Node;

import java.io.*;
import java.net.URL;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;

import static com.aws.Constants.*;

public class Utils {

    private static final Logger logger = LogManager.getLogger(Utils.class);

    static String encodeBase64(String content) {
        return java.util.Base64.getEncoder().encodeToString(content.getBytes());
    }

    static String generateRandomSuffix(int length) {
        return new SecureRandom().ints(length, 0, 36)
                .mapToObj(i -> i < 10 ? String.valueOf(i) :
                        String.valueOf((char) ('a' + i - 10)))
                .collect(Collectors.joining());
    }

    static void replaceInFile(String filePath, String outputPath, String replacement) {
        URL rootPath = Utils.class.getClassLoader().getResource("");
        File directory = new File(rootPath.getPath() + TRAINING_DATA_FOLDER_PATH);
        if(!directory.mkdirs()) {
            logger.error("Error creating folder or writing file: " + directory);
        }

        String notebookOutputPath = rootPath.getPath() + TRAINING_DATA_FOLDER_PATH + outputPath;
        try (BufferedReader reader = new BufferedReader(new FileReader(filePath));
             PrintWriter writer = new PrintWriter(new FileWriter(notebookOutputPath))) {

            String line;
            while ((line = reader.readLine()) != null) {
                // Replace the keyword in the current line
                String newLine = line.replace(BUCKET_NAME_PLACEHOLDER, replacement);
                writer.println(newLine);
            }
        } catch (IOException e) {
            logger.error("Error reading or writing file: " + filePath, e);
        }
    }

    static void addSuppressionForDataUploadToS3Bucket(Node node, String pattern) {
        final AtomicReference<IConstruct> childNode = new AtomicReference<>();
        node.getChildren().stream().forEach(iConstruct -> {
            System.out.println(iConstruct.toString());
            if (iConstruct.toString().startsWith(pattern)) {
                childNode.set(iConstruct);
            }
        });

        NagSuppressions.addResourceSuppressions(childNode.get(),
                Arrays.asList(
                        NagPackSuppression.builder().id(AWS_SOLUTIONS_L_1).reason(AWS_SOLUTIONS_L_1_REASON).build(),
                        NagPackSuppression.builder().id(AWS_SOLUTIONS_IAM_4).reason(AWS_SOLUTIONS_IAM_4_REASON).build(),
                        NagPackSuppression.builder().id(AWS_SOLUTIONS_IAM_5).reason(AWS_SOLUTIONS_IAM_5_REASON).build()),
                Boolean.TRUE);
    }
}
