package com.finscape.commonlib.utils;


import java.sql.Connection;
import java.sql.SQLException;

import javax.sql.DataSource;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.transaction.PlatformTransactionManager;

@Configuration
public class DatabaseConfig {

	// Fetching database connection properties from application.yml or properties
	@Value("${spring.datasource.url}")
	private String url;

	@Value("${spring.datasource.username}")
	private String username;

	@Value("${spring.datasource.password}")
	private String password;

	// Flag to determine if database credentials are encrypted
	@Value("${encDatabase:false}")
	private boolean encDatabase;

	/**
	 * Configures the DataSource bean for database connectivity. It also validates
	 * the database connection at startup to ensure proper credentials.
	 *
	 * @return DataSource object configured with database connection settings.
	 * @throws Exception if database connection fails.
	 */
	@Bean
	public DataSource dataSource() throws Exception {

		username = encDatabase ? getDecodedText(username) : username;
		password = encDatabase ? getDecodedText(password) : password;
		url = encDatabase ? getDecodedText(url) : url;

		// Create a new DriverManagerDataSource instance with database properties
		DriverManagerDataSource dataSource = new DriverManagerDataSource();
		dataSource.setUrl(url);
		dataSource.setUsername(username);
		dataSource.setPassword(password);

		// Validate database connection at startup to catch incorrect credentials early
		validateDatabaseConnection(dataSource);

//		log.info("Database connection is established successfully.");
		return dataSource;
	}

	/**
	 * Validates the database connection by attempting to establish a connection. If
	 * the credentials are incorrect, the application will fail at startup.
	 *
	 * @param dataSource The DataSource object to validate.
	 */
	private void validateDatabaseConnection(DataSource dataSource) {
		try (Connection connection = dataSource.getConnection()) {
			// Check if the connection is valid within a timeout of 60 seconds
			if (connection.isValid(60)) {
//				log.info("Database connection validated successfully.");
			} else {
				throw new SQLException("Database connection is invalid.");
			}
		} catch (SQLException e) {
//			log.error("Database connection failed: {}", e.getMessage());
			throw new RuntimeException(
					"Failed to connect to the database. Please check the credentials and connectivity.", e);
		}
	}

	/**
	 * Decrypts the given encrypted string using AES encryption.
	 *
	 * @param encodedCaptcha The encrypted value to be decrypted.
	 * @return The decrypted value as a plain-text string.
	 * @throws DecryptionException if decryption fails due to an incorrect password
	 *                             or encryption issue.
	 */
	public String getDecodedText(String encodedCaptcha) {
		String decodedCaptcha = "";
		try {
			DatabaseEncryption databaseEncryption = new DatabaseEncryption();

			decodedCaptcha = databaseEncryption.decryptPassword(encodedCaptcha);

		} catch (Exception e) {
//			log.error("Database connection is not established: " + e.getMessage());
			throw new RuntimeException("Password should be encrypted", e);
		}
		return decodedCaptcha;
	}

	/**
	 * Configures the transaction manager for managing database transactions.
	 *
	 * @param dataSource The DataSource bean to be used for transaction management.
	 * @return PlatformTransactionManager instance for handling transactions.
	 */
	@Bean
	public PlatformTransactionManager transactionManager(DataSource dataSource) {
		return new DataSourceTransactionManager(dataSource);
	}

}
