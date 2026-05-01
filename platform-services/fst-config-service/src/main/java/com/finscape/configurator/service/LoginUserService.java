package com.finscape.configurator.service;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import jakarta.servlet.http.HttpServletResponse;
import jakarta.transaction.Transactional;

import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.CreationHelper;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.xssf.usermodel.XSSFCellStyle;
import org.apache.poi.xssf.usermodel.XSSFFont;
import org.apache.poi.xssf.usermodel.XSSFRow;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.modelmapper.ModelMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.DefaultTransactionDefinition;
import org.springframework.util.Base64Utils;
import org.springframework.util.StringUtils;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.finscape.configurator.exception.MockException;
import com.finscape.configurator.response.LoginResponse;
import com.finscape.configurator.response.OAuthResponse;
import com.finscape.configurator.utils.ApplicationConstants;
import com.finscape.commonlib.dto.CbsUserMenuDto;
import com.finscape.commonlib.dto.LogInUserEntityDto;
import com.finscape.commonlib.dto.RoleListDto;
import com.finscape.commonlib.dto.UserListRoleDto;
import com.finscape.commonlib.dto.UserRoleDto;
import com.finscape.commonlib.model.LoginUserEntity;
import com.finscape.commonlib.model.LoginUserHistoryEntity;
import com.finscape.commonlib.model.UserRole;
import com.finscape.commonlib.model.UserRoleMapEntity;
import com.finscape.commonlib.model.UserRoleMapHistoryEntity;
import com.finscape.commonlib.repository.LoginUserHistoryRepository;
import com.finscape.commonlib.repository.LoginUserRepository;
import com.finscape.commonlib.repository.LoginUserSpecification;
import com.finscape.commonlib.repository.MenuesRepository;
import com.finscape.commonlib.repository.RoleRepository;
import com.finscape.commonlib.repository.UserRoleMapHistoryRepository;
import com.finscape.commonlib.repository.UserRoleMapRepository;
import com.finscape.commonlib.repository.UserRoleRepository;
import com.finscape.commonlib.request.ChangePasswordRequest;
import com.finscape.commonlib.request.LoginRequest;
import com.finscape.commonlib.request.LoginUserRequest;
import com.finscape.commonlib.request.LoginUserSearch;
import com.finscape.commonlib.request.RoleAndId;
import com.finscape.commonlib.request.UserRoleRequest;

@Service
@Transactional
public class LoginUserService {

	static Logger logger = LoggerFactory.getLogger(LoginUserService.class);

	@Autowired
	private LoginUserRepository loginUserRepository;

	@Autowired
	UserRoleRepository userRoleRepository;

	@Autowired
	PlatformTransactionManager transactionManager;

	@Autowired
	LoginUserHistoryRepository historyRepository;

	@Autowired
	UserRoleMapRepository userRoleMapRepository;

	@Autowired
	UserRoleMapHistoryRepository userRoleMapHistoryRepository;

	@Autowired
	MenuesRepository menuesRepository;

	@Autowired
	RoleRepository roleRepository;

	@Autowired
	@Qualifier("apiAlertMailSender")
	public MailSender mailSender;

	@Value("${user.oauth.clientId}")
	private String clientId;

	@Value("${user.oauth.clientSecret}")
	private String clientPwd;

	@Value("${user.basepath}")
	private String authBasePath;

	@Value("${user.oauthUrl}")
	private String oauthUrl;

	@Autowired
	Environment env;

	private WebClient webClient;

	final String RANDOM_PASSWORD_GENERATOR = "abcdefghijklmnopqrstuvwxyz123456789@$*";

	public List<LoginUserEntity> getUserInfoByEmail(String email) {
		return loginUserRepository.findByEmail(email);
	}

	public LoginUserEntity findByUserNameAndEmail(LoginUserRequest loginUserRequest) {
		short enabled = 1;
		return loginUserRepository.findByUserNameAndEmailAndEnabled(loginUserRequest.getUserName(),
				loginUserRequest.getEmail(), enabled);
	}

	public LoginUserEntity getUserInfoByUserName(String userName) {
		short enabled = 1;
		return loginUserRepository.findByUserNameAndEnabledAndAuthorizedStatus(userName, enabled,
				ApplicationConstants.AUTH_STATUS);
	}

	public LoginUserEntity getUserInfoById(Integer id) {
		LoginUserEntity userData = loginUserRepository.findByIdAndAuthorizedStatus(id,
				ApplicationConstants.AUTH_STATUS);
		return userData;
	}

	public ResponseEntity<Object> addUser(LoginUserRequest loginUserRequest) {
		ResponseEntity<Object> resp = null;
		Long userNameCount = null;

		try {
			userNameCount = loginUserRepository.countByUserNameIgnoreCase(loginUserRequest.getUserName());
		} catch (Exception ex) {
			logger.error("Unable to fetch role details", ex);
			resp = new ResponseEntity<Object>("{\"fail\": \"success\",\"message\":\"failed to fetch User...!\"}",
					HttpStatus.BAD_REQUEST);
		}
		if (userNameCount > 0) {
			resp = new ResponseEntity<Object>("{\"fail\": \"success\",\"message\":\"User name already exist...!\"}",
					HttpStatus.BAD_REQUEST);

		} else {
			Integer lastId = null;

			try {
				lastId = (loginUserRepository.getNextId() == null ? 0 : loginUserRepository.getNextId()) + 1;

			} catch (Exception ex) {
				logger.error("Unable to fetch user getNextId :", ex);
				List<String> errors = new ArrayList<>();
				errors.add(ex.getMessage());
				resp = new ResponseEntity<Object>("{\"status\": \"fail\",\"message\":\"Unable to generate the id.\"}",
						HttpStatus.BAD_REQUEST);
			}

			LoginUserEntity sessionData = loginUserRepository.findByIdAndAuthorizedStatus(loginUserRequest.getUserId(),
					ApplicationConstants.AUTH_STATUS);

			LoginUserEntity loginUserEntity = new LoginUserEntity();
			loginUserEntity.setId(lastId);
			loginUserEntity.setEmail(loginUserRequest.getEmail());
			loginUserEntity.setEnabled((short) 0);
			loginUserEntity.setMobileNo(loginUserRequest.getMobileNo());
			loginUserEntity.setUserName(loginUserRequest.getUserName());
			loginUserEntity.setCreatedBy(loginUserRequest.getUserId());
			loginUserEntity.setCreatedDate(new Date());
			loginUserEntity.setVersionNo(1);
			loginUserEntity.setAuthorizedStatus(ApplicationConstants.INIT_STATUS);
			String randomPassword = randomPasswordGenerator();
			loginUserEntity.setPassword(new BCryptPasswordEncoder().encode(randomPassword));
			loginUserEntity.setUserRoleMap(new ArrayList<>());

			for (RoleAndId roleAndId : loginUserRequest.getRoles()) {
				UserRoleMapEntity userRoleMapEntityadd = new UserRoleMapEntity();
				userRoleMapEntityadd.setRoleId(roleAndId.getRoleId());
				userRoleMapEntityadd.setUrmap(loginUserEntity);
				loginUserEntity.getUserRoleMap().add(userRoleMapEntityadd);

			}
			loginUserEntity = loginUserRepository.save(loginUserEntity);

			resp = new ResponseEntity<Object>("{\"status\": \"success\",\"message\":\"User intiated successfully \"}",
					// "{\"status\": \"success\",\"message\":\"User created successfully and
					// password will send to mail soon.\"}",
					new HttpHeaders(), HttpStatus.OK);
		}

		return resp;
	}

	public ResponseEntity<Object> passwordReset(LoginUserEntity loginUserEntity) {

		ResponseEntity<Object> resp = null;
		String randomPassword = randomPasswordGenerator();
		loginUserEntity.setPassword(new BCryptPasswordEncoder().encode(randomPassword));
		loginUserEntity = loginUserRepository.save(loginUserEntity);
		if (loginUserEntity.getId() > 0) {
			String filePath = env.getProperty("apiNotifiction.resetPasswordTemplate");
			mailSender.emailPassword(loginUserEntity, randomPassword, filePath, "Password Reset for API Manager");
			resp = new ResponseEntity<Object>(
					"{\"status\": \"success\",\"message\":\"Password reset successful and check your email for credentials.\"}",
					new HttpHeaders(), HttpStatus.OK);
		} else {
			resp = new ResponseEntity<Object>(
					"{\"status\": \"fail\",\"message\":\"Unable to reset password. Please contact administrator.\"}",
					new HttpHeaders(), HttpStatus.INTERNAL_SERVER_ERROR);
		}
		return resp;
	}

	public LoginUserEntity updateUser(Integer id, LoginUserEntity userUser) {
		LoginUserEntity loginUserEntity = loginUserRepository.findById(id);
		loginUserEntity.setUserName(userUser.getUserName());
		loginUserEntity.setPassword(userUser.getPassword());
		loginUserEntity.setEnabled(userUser.getEnabled());
		return loginUserRepository.save(loginUserEntity);
	}

	public ResponseEntity<Object> deleteUser(Integer id, Integer userId, Integer versionNo) {

		LoginUserEntity sessionData = loginUserRepository.findByIdAndAuthorizedStatus(userId,
				ApplicationConstants.AUTH_STATUS);

		try {
			LoginUserEntity loginUserEntity = loginUserRepository.findByIdAndVersionNo(id, versionNo);

			LoginUserHistoryEntity userHistoryEntity = new LoginUserHistoryEntity();
			userHistoryEntity.setId(loginUserEntity.getId());
			userHistoryEntity.setEmail(loginUserEntity.getEmail());
			userHistoryEntity.setMobileNo(loginUserEntity.getMobileNo());
			userHistoryEntity.setEnabled(loginUserEntity.getEnabled());
			if (loginUserEntity.getModifiedBy() != null) {
				userHistoryEntity.setModifiedBy(loginUserEntity.getModifiedBy());
				userHistoryEntity.setUpdatedDate(loginUserEntity.getUpdatedDate());
			} else if (loginUserEntity.getAuthorizedBy() != null) {
				userHistoryEntity.setAuthorizedBy(loginUserEntity.getAuthorizedBy());
				userHistoryEntity.setAuthorizedDate(loginUserEntity.getAuthorizedDate());
			}
			userHistoryEntity.setAuthorizedStatus(loginUserEntity.getAuthorizedStatus());
			userHistoryEntity.setVersionNo(loginUserEntity.getVersionNo());
			userHistoryEntity.setEnabled(loginUserEntity.getEnabled());
			userHistoryEntity.setUserName(loginUserEntity.getUserName());
			userHistoryEntity.setPassword(loginUserEntity.getPassword());
			userHistoryEntity.setCurrentLoginTime(loginUserEntity.getCurrentLoginTime());
			userHistoryEntity.setLastLoginTime(loginUserEntity.getLastLoginTime());
			userHistoryEntity.setCreatedBy(loginUserEntity.getCreatedBy());
			userHistoryEntity.setCreatedDate(loginUserEntity.getCreatedDate());
			userHistoryEntity.setLastLoginTime(loginUserEntity.getLastLoginTime());
			userHistoryEntity.setCurrentLoginTime(loginUserEntity.getCurrentLoginTime());
			try {

				historyRepository.save(userHistoryEntity);

				loginUserRepository.deleteByIdAndVersionNo(id, versionNo);

			} catch (Exception e) {
				return new ResponseEntity<Object>("{\"status\": \"fail\",\"message\":\"Delete User Faild..!\"}",
						new HttpHeaders(), HttpStatus.BAD_REQUEST);
			}

			return new ResponseEntity<Object>(
					"{\"status\": \"success\",\"message\":\"User is deleted successfull..!\"}", new HttpHeaders(),
					HttpStatus.OK);

		} catch (Exception e) {
			return new ResponseEntity<Object>("{\"status\": \"fail\",\"message\":\"Please enter valid data..!\"}",
					new HttpHeaders(), HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	public ResponseEntity<Object> changePassword(ChangePasswordRequest request) {
		short enabled = 1;
		LoginUserEntity loginUserEntity = loginUserRepository.findByUserNameAndEnabled(request.getUserName(), enabled);

		if (loginUserEntity != null) {
			BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

			if (!encoder.matches(request.getOldPassword(), loginUserEntity.getPassword())) {
				return new ResponseEntity<Object>(
						"{\"status\": \"fail\",\"message\":\"Entered old password is wrong\"}", new HttpHeaders(),
						HttpStatus.INTERNAL_SERVER_ERROR);
			}
			if (encoder.matches(request.getPassword(), loginUserEntity.getPassword())) {
				return new ResponseEntity<Object>(
						"{\"status\": \"fail\",\"message\":\"Old password should not be same as new password\"}",
						new HttpHeaders(), HttpStatus.INTERNAL_SERVER_ERROR);
			}
			loginUserEntity.setPassword(new BCryptPasswordEncoder().encode(request.getPassword()));
			loginUserRepository.save(loginUserEntity);
			return new ResponseEntity<Object>(
					"{\"status\": \"success\",\"message\":\"Password changed successfully..!\"}", new HttpHeaders(),
					HttpStatus.OK);
		} else {
			return new ResponseEntity<Object>("{\"status\": \"fail\",\"message\":\"Please enter valid data..!\"}",
					new HttpHeaders(), HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	@Transactional(rollbackOn = { Exception.class })
	public ResponseEntity<Object> updateUserDetails(LoginUserRequest req) {

		logger.info("In UserUserService.updateUserDetails()");
		ResponseEntity<Object> resp = null;
		List<LoginUserEntity> userList = null;

		try {
			userList = loginUserRepository.fetchListById(req.getId());
		} catch (Exception ex) {
			logger.info("Exception in UserUserService(getById()");
			resp = new ResponseEntity<Object>("{\"status\": \"fail\",\"message\":\"Failed to update the User...!\"}",
					HttpStatus.BAD_REQUEST);
		}

		LoginUserEntity newDublicate = new LoginUserEntity();
		for (LoginUserEntity loginUserEntity : userList) {
			if (loginUserEntity.getVersionNo() == req.getVersionNo()) {
				newDublicate.setId(loginUserEntity.getId());
				newDublicate.setUserName(loginUserEntity.getUserName());
				newDublicate.setPassword(loginUserEntity.getPassword());
				newDublicate.setEmail(loginUserEntity.getEmail());
				newDublicate.setMobileNo(loginUserEntity.getMobileNo());
				newDublicate.setEnabled(loginUserEntity.getEnabled());
				newDublicate.setModifiedBy(req.getUserId());
				newDublicate.setUpdatedDate(new Date());
				newDublicate.setAuthorizedBy(loginUserEntity.getAuthorizedBy());
				newDublicate.setAuthorizedDate(loginUserEntity.getAuthorizedDate());
				newDublicate.setAuthorizedStatus(loginUserEntity.getAuthorizedStatus());
				newDublicate.setVersionNo(loginUserEntity.getVersionNo());
				newDublicate.setCreatedBy(req.getUserId());
				newDublicate.setCreatedBy(loginUserEntity.getCreatedBy());
			}
		}

		LoginUserEntity updatingUserDetails = loginUserRepository.findByIdAndAuthorizedStatus(req.getUserId(),
				ApplicationConstants.AUTH_STATUS);

		if (userList.size() == 1) {
			if (newDublicate.getAuthorizedStatus().equals(ApplicationConstants.INIT_STATUS)) {

				newDublicate.setId(req.getId());
				newDublicate.setUserName(req.getUserName());
				newDublicate.setEmail(req.getEmail());
				newDublicate.setMobileNo(req.getMobileNo());
				newDublicate.setEnabled(req.getEnabled());
				newDublicate.setModifiedBy(req.getUserId());
				newDublicate.setUpdatedDate(new Date());
				newDublicate.setVersionNo(newDublicate.getVersionNo());
				if (req.getEnabled()==1) {
					newDublicate.setBlockedStatus(ApplicationConstants.UNBLOCK);
				}
				newDublicate.setUserRoleMap(new ArrayList<>());

				userRoleMapRepository.deleteByUserIdAndUserVersionNo(req.getId(), req.getVersionNo());

				for (RoleAndId roleAndId : req.getRoles()) {
					UserRoleMapEntity userRoleMapEntityadd = new UserRoleMapEntity();
					userRoleMapEntityadd.setRoleId(roleAndId.getRoleId());
					userRoleMapEntityadd.setUrmap(newDublicate);
					newDublicate.getUserRoleMap().add(userRoleMapEntityadd);

				}

				try {
					loginUserRepository.save(newDublicate);
					return new ResponseEntity<Object>(
							"{\"status\": \"success\",\"message\":\"User updated successfull...!\"}", new HttpHeaders(),
							HttpStatus.OK);

				} catch (Exception ex6) {

					return new ResponseEntity<Object>(
							"{\"status\": \"fail\",\"message\":\"Failed to update the User...!\"}", new HttpHeaders(),
							HttpStatus.BAD_REQUEST);

				}

			} else if (newDublicate.getAuthorizedStatus().equals(ApplicationConstants.REJECT_STATUS)) {
				newDublicate.setId(req.getId());
				newDublicate.setUserName(req.getUserName());
				newDublicate.setEmail(req.getEmail());
				newDublicate.setMobileNo(req.getMobileNo());
				newDublicate.setEnabled(req.getEnabled());
				newDublicate.setAuthorizedStatus(ApplicationConstants.INIT_STATUS);
				newDublicate.setEnabled(req.getEnabled());
				newDublicate.setModifiedBy(req.getUserId());
				newDublicate.setUpdatedDate(new Date());
				newDublicate.setAuthorizedBy(0);
				newDublicate.setAuthorizedDate(null);

				try {
					loginUserRepository.save(newDublicate);
					resp = new ResponseEntity<Object>(
							"{\"status\": \"success\",\"message\":\"User updated successfull...!\"}", new HttpHeaders(),
							HttpStatus.OK);
				} catch (Exception ex1) {

					resp = new ResponseEntity<Object>(
							"{\"status\": \"fail\",\"message\":\"Failed to update the User......!\"}",
							HttpStatus.BAD_REQUEST);
				}
			} else if (newDublicate.getAuthorizedStatus().equals(ApplicationConstants.AUTH_STATUS)) {
				newDublicate.setId(req.getId());
				newDublicate.setUserName(req.getUserName());
				newDublicate.setEmail(req.getEmail());
				newDublicate.setMobileNo(req.getMobileNo());
				newDublicate.setEnabled(req.getEnabled());
				newDublicate.setUpdatedDate(new Date());
				newDublicate.setAuthorizedStatus(ApplicationConstants.INIT_STATUS);
				newDublicate.setCreatedBy(req.getUserId());
				newDublicate.setCreatedDate(new Date());
				newDublicate.setModifiedBy(req.getUserId());
				newDublicate.setUpdatedDate(new Date());
				newDublicate.setAuthorizedBy(0);
				newDublicate.setAuthorizedDate(null);
				newDublicate.setVersionNo(req.getVersionNo() + 1);
				newDublicate.setOperation(req.getOperation());
				if (req.getEnabled()==1) {
					newDublicate.setBlockedStatus(ApplicationConstants.UNBLOCK);
				}
				newDublicate.setUserRoleMap(new ArrayList<>());

				for (RoleAndId roleAndId : req.getRoles()) {
					UserRoleMapEntity userRoleMapEntityadd = new UserRoleMapEntity();
					userRoleMapEntityadd.setRoleId(roleAndId.getRoleId());
					userRoleMapEntityadd.setUrmap(newDublicate);
					newDublicate.getUserRoleMap().add(userRoleMapEntityadd);

				}

				try {
					loginUserRepository.save(newDublicate);

					if (req.getOperation().equalsIgnoreCase("D")) {
						resp = new ResponseEntity<Object>(
								"{\"status\": \"success\",\"message\":\"User Delete operation Intiated successfull...!\"}",
								new HttpHeaders(), HttpStatus.OK);
					} else {
						resp = new ResponseEntity<Object>(
								"{\"status\": \"success\",\"message\":\"User updated successfull...!\"}",
								new HttpHeaders(), HttpStatus.OK);
					}
				} catch (Exception ex1) {

					resp = new ResponseEntity<Object>(
							"{\"status\": \"fail\",\"message\":\"Failed to update the User......!\"}",
							HttpStatus.BAD_REQUEST);
				}
			}
		} else if (userList.size() == 2) {

			if (newDublicate.getAuthorizedStatus().equals(ApplicationConstants.AUTH_STATUS)) {
				resp = new ResponseEntity<Object>(
						"{\"status\": \"fail\",\"message\":\"This version cannot be modified, as the updated version is pending for authorization.......!\"}",
						HttpStatus.BAD_REQUEST);

			} else if (newDublicate.getAuthorizedStatus().equals(ApplicationConstants.INIT_STATUS)) {
				if (newDublicate.getModifiedBy() == (req.getUserId())) {
					newDublicate.setId(req.getId());
					newDublicate.setEmail(req.getEmail());
					newDublicate.setMobileNo(req.getMobileNo());
					newDublicate.setEnabled(req.getEnabled());
					newDublicate.setModifiedBy(req.getUserId());
					newDublicate.setUpdatedDate(new Date());
					newDublicate.setCreatedBy(req.getUserId());
					newDublicate.setCreatedDate(new Date());
					if (req.getEnabled()==1) {
						newDublicate.setBlockedStatus(ApplicationConstants.UNBLOCK);
					}
					newDublicate.setUserRoleMap(new ArrayList<>());

					userRoleMapRepository.deleteByUserIdAndUserVersionNo(req.getUserId(), req.getVersionNo());

					for (RoleAndId roleAndId : req.getRoles()) {
						UserRoleMapEntity userRoleMapEntityadd = new UserRoleMapEntity();
						userRoleMapEntityadd.setRoleId(roleAndId.getRoleId());
						userRoleMapEntityadd.setUrmap(newDublicate);
						newDublicate.getUserRoleMap().add(userRoleMapEntityadd);

					}

					try {
						loginUserRepository.save(newDublicate);

						return new ResponseEntity<Object>(
								"{\"status\": \"success\",\"message\":\"User modified successfull..!\"}",
								new HttpHeaders(), HttpStatus.OK);

					} catch (Exception ex3) {

						return new ResponseEntity<Object>(
								"{\"status\": \"fail\",\"message\":\"This operation could not be completed as an error occurred, while saving user details in the database!..!\"}",
								new HttpHeaders(), HttpStatus.BAD_REQUEST);

					}
				} else {

					return new ResponseEntity<Object>(
							"{\"status\": \"fail\",\"message\":\"Modification of this version is not permissible, as current user is not the Remark owner...!\"}",
							new HttpHeaders(), HttpStatus.BAD_REQUEST);

				}
			}
		} else {

			return new ResponseEntity<Object>("{\"status\": \"fail\",\"message\":\"User and version not found...!\"}",
					new HttpHeaders(), HttpStatus.BAD_REQUEST);

		}

		return resp;
	}

	public String randomPasswordGenerator() {

		final int N = RANDOM_PASSWORD_GENERATOR.length();
		String randomString = "";
		try {
			Random rd = new Random();
			int iLength = 8;
			StringBuilder sb = new StringBuilder(iLength);
			for (int i = 0; i < iLength; i++) {
				int charat = rd.nextInt(N);
				sb.append(RANDOM_PASSWORD_GENERATOR.charAt(charat));
			}
			randomString = sb.toString();
		} catch (Exception ex) {

			randomString = "TeKESBAdmin@1";
			return randomString;
		}
		return randomString;
	}

	public LoginResponse login(LoginRequest loginReq) throws Exception {

		logger.info("*** login processing started ***" + loginReq.getUserName());

		LoginResponse response = null;
		OAuthResponse oauthResp = null;
		boolean isUnAuthorized=false;
		try {

			webClient = WebClient.builder().baseUrl(oauthUrl).defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_FORM_URLENCODED_VALUE)
					// .filter(logRequest())
					.build();

			oauthResp = webClient.post().uri(authBasePath + "/oauth/token")
					.header("Authorization", "Basic " + Base64Utils.encodeToString((clientId + ":" + clientPwd).getBytes("UTF-8")))
					.body(BodyInserters.fromFormData("username", loginReq.getUserName()).with("password", loginReq.getPassword()).with("grant_type", "password"))
					.retrieve().bodyToMono(OAuthResponse.class).block();

			logger.debug("OAuth response:" + oauthResp);

		} catch (Exception e) {
			logger.error("error occurred during login", e);
			if (e instanceof WebClientResponseException.Unauthorized || e instanceof WebClientResponseException.BadRequest) {
				isUnAuthorized=true;
			} else {
				List<String> errors = new ArrayList<>();
				errors.add("Unable to connect to the authorization server, please contact Bank");
				throw new MockException("MSG-0002", errors);
			}
		}
		LoginUserEntity user = loginUserRepository.findByUserNameAndAuthorizedStatus(loginReq.getUserName(), ApplicationConstants.AUTH_STATUS);
		if (user != null && isUnAuthorized) {
		    int failedCount = user.getFailedLoginCount() + 1;
		    if (failedCount >= 3) {
	            loginUserRepository.updateFailedLoginStatus(user.getId(), user.getVersionNo(), "Y", failedCount, (short) 0);
	            // Send email to the user indicating that their account is blocked
	            String subject = "Account Blocked";
	            String messageText = "Dear " + user.getUserName() + ",<br><br><br>"
	                    + "Your account with email " + user.getEmail() + " has been blocked due to multiple failed login attempts. Please contact support.<br><br><br>"
	                    + "Best regards,<br>Your API Manager Team";
	            mailSender.sendBlockedUserEmail(user, subject, messageText);
	        } else {
	            loginUserRepository.updateFailedLoginStatus(user.getId(), user.getVersionNo(), "N", failedCount, (short) 1);
	        }
	  	}
		
		if (user == null) {
			List<String> errors = new ArrayList<>();
			errors.add("Invalid Login Attempt. user not found...!");
			throw new MockException("MSG-0005", errors);
		} else if (user.getAuthorizedStatus().equalsIgnoreCase(ApplicationConstants.REJECT_STATUS)) {
			List<String> errors = new ArrayList<>();
			errors.add("Unable to Login. User is Rejected");
			throw new MockException("MSG-0006", errors);
		} else if ("Y".equals(user.getBlockedStatus())) {
			List<String> errors = new ArrayList<>();
			errors.add("Failed to Login. User is blocked. ");
			throw new MockException("MSG-0006", errors);
		} else if (user.getEnabled() == (short) 0) {
			List<String> errors = new ArrayList<>();
			errors.add("Failed to Login. User is disabled");
			throw new MockException("MSG-0006", errors);
		} else if (user.getAuthorizedStatus().equalsIgnoreCase(ApplicationConstants.AUTH_STATUS)) {
			if (user != null && oauthResp != null && !StringUtils.isEmpty(oauthResp.getAccessToken())) {
				
				loginUserRepository.updateTime(user.getCurrentLoginTime(), new Date(), user.getId());
				
				response = LoginResponse.builder().userId(user.getId()).userName(user.getUserName())
						.lastLoginTime(user.getLastLoginTime()).access_token(oauthResp.getAccessToken())
						.refresh_token(oauthResp.getRefreshToken()).token_type(oauthResp.getTokenType())
						.expires_in(oauthResp.getExpiresIn()).versionNo(user.getVersionNo()).build();
			} else {

				List<String> errors = new ArrayList<>();
				errors.add("Invalid Login Attempt.");
				throw new MockException("MSG-0003", errors);
			}
		} else {
			List<String> errors = new ArrayList<>();
			errors.add("Invalid Login Attempt. User not authorized");
			throw new MockException("MSG-0004", errors);
		}

		return response;
	}

	public Map<String, Object> findPaginatedUserList(LoginUserSearch loginUserSearch, Pageable paging) {
		ObjectMapper mapper = new ObjectMapper();
		mapper.configure(SerializationFeature.FAIL_ON_EMPTY_BEANS, false);
		mapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

		LoginUserSpecification spec = new LoginUserSpecification(loginUserSearch);
		Page<LoginUserEntity> pageResult = null;
		Page<LogInUserEntityDto> dtos;
		Map<String, Object> response = new HashMap<>();

		try {
			pageResult = loginUserRepository.findAll(spec, paging);
			dtos = pageResult.map(obj -> mapper.convertValue(obj, LogInUserEntityDto.class));

			for (LogInUserEntityDto dto : dtos.getContent()) {
				List<UserListRoleDto> userListRoleDtoList = userRoleRepository.findAllUserRoleList(dto.getId(), dto.getVersionNo());
				dto.setRoles(userListRoleDtoList);
			}

			response.put("userDetails", dtos.getContent());
			response.put("currentPage", pageResult.getNumber());
			response.put("totalItems", pageResult.getTotalElements());
			response.put("totalPages", pageResult.getTotalPages());

		} catch (Exception ex) {
			ex.printStackTrace();
		}
		return response;
	}

	public LogInUserEntityDto userdetails(LoginUserRequest loginUserRequest) {

		LoginUserEntity loginUserEntity = loginUserRepository.findByIdAndVersionNo(loginUserRequest.getId(), loginUserRequest.getVersionNo());
		ModelMapper loginUser = new ModelMapper();
		LogInUserEntityDto logInUserEntityDto = loginUser.map(loginUserEntity, LogInUserEntityDto.class);

		// LogInUserEntityDto logInUserEntityDto = new LogInUserEntityDto();

		List<UserListRoleDto> userListRoleDto = userRoleRepository.findAllUserRoleList(loginUserRequest.getId(), loginUserRequest.getVersionNo());
		logInUserEntityDto.setRoles(userListRoleDto);

		return logInUserEntityDto;

	}

	public ResponseEntity<Object> authorizeUser(LoginUserRequest request) {

		logger.info("*****UserUserService.authorizeUser*****");
		ResponseEntity<Object> resp = null;
		LoginUserEntity loginUserEntity = null;
		LoginUserEntity authStatusRowPresent = null;

		try {
			loginUserEntity = loginUserRepository.findByIdAndVersionNo(request.getId(), request.getVersionNo());

			if (loginUserEntity == null) {
				resp = new ResponseEntity<Object>(
						"{\"status\": \"success\",\"message\":\"User not found matching with this userName and version No..!\"}",
						HttpStatus.BAD_REQUEST);

			}
		} catch (Exception ex) {
			logger.error("Exception in findByIdAndVersionNo()", ex);

			resp = new ResponseEntity<Object>(
					"{\"status\": \"success\",\"message\":\"Unable to fetch the details..!\"}", HttpStatus.BAD_REQUEST);
		}

		LoginUserEntity updatingUserDetails = loginUserRepository.findByIdAndAuthorizedStatus(request.getUserId(),
				ApplicationConstants.AUTH_STATUS);

		if (loginUserEntity != null) {
			if (request.getAuthorizedStatus().equalsIgnoreCase(ApplicationConstants.REJECT_STATUS)) {

				try {
					loginUserEntity.setAuthorizedBy(request.getUserId());
					loginUserEntity.setAuthorizedDate(new Date());
					loginUserEntity.setAuthorizedStatus(request.getAuthorizedStatus());
					loginUserEntity.setModifiedBy(request.getUserId());
					loginUserEntity.setUpdatedDate(new Date());
					loginUserEntity.setEnabled((short) 0);

					loginUserRepository.save(loginUserEntity);

					LoginUserHistoryEntity userHistoryEntity = new LoginUserHistoryEntity();
					userHistoryEntity.setId(loginUserEntity.getId());
					userHistoryEntity.setEmail(loginUserEntity.getEmail());
					userHistoryEntity.setMobileNo(loginUserEntity.getMobileNo());
					userHistoryEntity.setEnabled(loginUserEntity.getEnabled());
					if (loginUserEntity.getModifiedBy() != null) {
						userHistoryEntity.setModifiedBy(loginUserEntity.getModifiedBy());
						userHistoryEntity.setUpdatedDate(loginUserEntity.getUpdatedDate());
					} else if (loginUserEntity.getAuthorizedBy() != null) {
						userHistoryEntity.setAuthorizedBy(loginUserEntity.getAuthorizedBy());
						userHistoryEntity.setAuthorizedDate(loginUserEntity.getAuthorizedDate());
					}
					userHistoryEntity.setAuthorizedStatus(loginUserEntity.getAuthorizedStatus());
					userHistoryEntity.setVersionNo(loginUserEntity.getVersionNo());
					userHistoryEntity.setEnabled(loginUserEntity.getEnabled());
					userHistoryEntity.setUserName(loginUserEntity.getUserName());
					userHistoryEntity.setPassword(loginUserEntity.getPassword());
					userHistoryEntity.setCurrentLoginTime(loginUserEntity.getCurrentLoginTime());
					userHistoryEntity.setLastLoginTime(loginUserEntity.getLastLoginTime());
					userHistoryEntity.setCreatedBy(loginUserEntity.getCreatedBy());
					userHistoryEntity.setCreatedDate(loginUserEntity.getCreatedDate());
					userHistoryEntity.setLastLoginTime(loginUserEntity.getLastLoginTime());
					userHistoryEntity.setCurrentLoginTime(loginUserEntity.getCurrentLoginTime());
					userHistoryEntity.setOperation(loginUserEntity.getOperation());
					userHistoryEntity.setBlockedStatus(loginUserEntity.getBlockedStatus());
					userHistoryEntity.setFailedLoginCount(loginUserEntity.getFailedLoginCount());
					
					try {

						historyRepository.save(userHistoryEntity);

						userRoleMapRepository.deleteByUserIdAndUserVersionNo(request.getId(), request.getVersionNo());

						loginUserRepository.deleteByIdAndVersionNoAndAuthorizedStatus(request.getId(),
								request.getVersionNo(), ApplicationConstants.REJECT_STATUS);

					} catch (Exception e) {
						e.printStackTrace();
					}
					resp = new ResponseEntity<Object>(
							"{\"status\": \"success\",\"message\":\"User Rejected successfully...!\"}", HttpStatus.OK);

				} catch (Exception e) {
					resp = new ResponseEntity<Object>(
							"{\"status\": \"faild\",\"message\":\"User Rejected failed...!\"}", HttpStatus.BAD_REQUEST);

				}

			} else if (loginUserEntity.getAuthorizedStatus().equals(ApplicationConstants.AUTH_STATUS)) {

				resp = new ResponseEntity<Object>("{\"status\": \"fail\",\"message\":\"User already authorized.!\"}",
						new HttpHeaders(), HttpStatus.BAD_REQUEST);
			} else {
				try {
					authStatusRowPresent = loginUserRepository.findByIdAndAuthorizedStatus(request.getId(),
							ApplicationConstants.AUTH_STATUS);

				} catch (Exception ex1) {
					logger.error("Exception in findByIdAndAuthorizedStatus()", ex1);
					resp = new ResponseEntity<Object>(
							"{\"status\": \"fail\",\"message\":\"Unable to fetch the User, please contact team...!\"}",
							HttpStatus.BAD_REQUEST);
				}

				loginUserEntity.setAuthorizedBy(request.getUserId());
				loginUserEntity.setAuthorizedDate(new Date());
				loginUserEntity.setAuthorizedStatus(ApplicationConstants.AUTH_STATUS);
				loginUserEntity.setModifiedBy(request.getUserId());
				loginUserEntity.setUpdatedDate(new Date());
				loginUserEntity.setFailedLoginCount(0);

				if (loginUserEntity.getEnabled() == (short) 0) {
					loginUserEntity.setEnabled((short) 1);
				}

				if (authStatusRowPresent == null) {
					try {
						loginUserRepository.save(loginUserEntity);

						int count = loginUserRepository.getIdCount(request.getId());
						if (count == 1) {
							String randomPassword = randomPasswordGenerator();
							logger.info("userName : " + loginUserEntity.getUserName());
							logger.info("password : " + randomPassword);
							loginUserEntity.setPassword(new BCryptPasswordEncoder().encode(randomPassword));
							String filePath = env.getProperty("apiNotifiction.createUserTemplate");
							mailSender.emailPassword(loginUserEntity, randomPassword, filePath,
									"API Manager Credentials");
						} else {
							resp = new ResponseEntity<Object>(
									"{\"status\": \"fail\",\"message\":\"Unable to create user. Please contact administrator.\"}",
									new HttpHeaders(), HttpStatus.INTERNAL_SERVER_ERROR);
						}

						resp = new ResponseEntity<Object>(
								"{\"status\": \"success\",\"message\":\"User authorization was successful. Please check your email for the credentials...!\"}",
								new HttpHeaders(), HttpStatus.OK);

					} catch (Exception ex4) {
						logger.error("Unable to save user", ex4);
						resp = new ResponseEntity<Object>(
								"{\"status\": \"fail\",\"message\":\"User failed to save..!\"}", new HttpHeaders(),
								HttpStatus.BAD_REQUEST);

					}
				} else {
					TransactionStatus transactionStatus = null;
					try {
						DefaultTransactionDefinition def = new DefaultTransactionDefinition();
						def.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRED);
						transactionStatus = transactionManager.getTransaction(def);

						LoginUserHistoryEntity userHistoryEntity = new LoginUserHistoryEntity();
						userHistoryEntity.setId(authStatusRowPresent.getId());
						userHistoryEntity.setEmail(authStatusRowPresent.getEmail());
						userHistoryEntity.setMobileNo(authStatusRowPresent.getMobileNo());
						userHistoryEntity.setEnabled(authStatusRowPresent.getEnabled());
						if (authStatusRowPresent.getModifiedBy() != null) {
							userHistoryEntity.setModifiedBy(authStatusRowPresent.getModifiedBy());
							userHistoryEntity.setUpdatedDate(authStatusRowPresent.getUpdatedDate());
						}

						userHistoryEntity.setAuthorizedBy(authStatusRowPresent.getAuthorizedBy());
						userHistoryEntity.setAuthorizedDate(authStatusRowPresent.getAuthorizedDate());
						userHistoryEntity.setAuthorizedStatus(authStatusRowPresent.getAuthorizedStatus());
						userHistoryEntity.setVersionNo(authStatusRowPresent.getVersionNo());
						userHistoryEntity.setEnabled(authStatusRowPresent.getEnabled());
						userHistoryEntity.setUserName(authStatusRowPresent.getUserName());
						userHistoryEntity.setPassword(authStatusRowPresent.getPassword());
						userHistoryEntity.setCurrentLoginTime(authStatusRowPresent.getCurrentLoginTime());
						userHistoryEntity.setLastLoginTime(authStatusRowPresent.getLastLoginTime());
						userHistoryEntity.setCreatedBy(authStatusRowPresent.getCreatedBy());
						userHistoryEntity.setCreatedDate(authStatusRowPresent.getCreatedDate());
						userHistoryEntity.setLastLoginTime(authStatusRowPresent.getLastLoginTime());
						userHistoryEntity.setCurrentLoginTime(authStatusRowPresent.getCurrentLoginTime());
						userHistoryEntity.setOperation(authStatusRowPresent.getOperation());
						userHistoryEntity.setBlockedStatus(loginUserEntity.getBlockedStatus());
						userHistoryEntity.setFailedLoginCount(loginUserEntity.getFailedLoginCount());
						
						loginUserEntity.setModifiedBy(loginUserEntity.getModifiedBy());
						loginUserEntity.setUpdatedDate(loginUserEntity.getUpdatedDate());

						loginUserRepository.save(loginUserEntity);

						List<UserRoleMapEntity> userRoleMapEntity = userRoleMapRepository.findByUserIdAndUserVersionNo(
								authStatusRowPresent.getId(), authStatusRowPresent.getVersionNo());

						for (UserRoleMapEntity userRoleMap : userRoleMapEntity) {
							UserRoleMapHistoryEntity userRoleMapHistoryEntity = new UserRoleMapHistoryEntity();
							userRoleMapHistoryEntity.setUserRoleId(userRoleMap.getUserRoleId());
							userRoleMapHistoryEntity.setRoleId(userRoleMap.getRoleId());
							userRoleMapHistoryEntity.setUserId(userRoleMap.getUserId());
							userRoleMapHistoryEntity.setUserVersionNo(userRoleMap.getUserVersionNo());
							userRoleMapHistoryRepository.save(userRoleMapHistoryEntity);
						}

						loginUserRepository.deleteByIdAndVersionNoAndAuthorizedStatus(authStatusRowPresent.getId(),
								authStatusRowPresent.getVersionNo(), ApplicationConstants.AUTH_STATUS);

						if (loginUserEntity.getOperation().equalsIgnoreCase("D")) {
							loginUserRepository.deleteByIdAndVersionNoAndAuthorizedStatus(authStatusRowPresent.getId(),
									authStatusRowPresent.getVersionNo() + 1, ApplicationConstants.AUTH_STATUS);
						}
						historyRepository.save(userHistoryEntity);

						transactionManager.commit(transactionStatus);
						return new ResponseEntity<Object>(
								"{\"status\": \"success\",\"message\":\"User authorized successfull..!\"}",
								new HttpHeaders(), HttpStatus.OK);

					} catch (Exception ex2) {
						if (transactionStatus != null) {
							transactionManager.rollback(transactionStatus);
						}
						logger.error("Unable to save User", ex2);
						resp = new ResponseEntity<Object>(
								"{\"status\": \"success\",\"message\":\"User authorized Successfully..!\"}",
								HttpStatus.OK);

					}
				}
			}
		} else {
			resp = new ResponseEntity<Object>("{\"status\": \"fail\",\"message\":\"User not found..!\"}",
					HttpStatus.BAD_REQUEST);
		}

		return resp;
	}

	public void exportUserExcel(HttpServletResponse response) {
		logger.info("*****LoginUserService.exportUserExcel*****");

		List<Object[]> loginUsers = loginUserRepository.getAllData();

		response.setContentType("application/vnd.ms-excel");
		response.setHeader("Content-Disposition", "attachment; filename=User_Report.xlsx");
		try (XSSFWorkbook workbook = new XSSFWorkbook()) {
			XSSFSheet sheet = workbook.createSheet("Login Users");
			CellStyle dateCellStyle = workbook.createCellStyle();
			CreationHelper createHelper = workbook.getCreationHelper();
			dateCellStyle.setDataFormat(createHelper.createDataFormat().getFormat("dd-MM-yyyy hh:mm:ss"));

			XSSFCellStyle borderCellStyle = workbook.createCellStyle();
			borderCellStyle.setBorderTop(BorderStyle.THIN);
			borderCellStyle.setBorderBottom(BorderStyle.THIN);
			borderCellStyle.setBorderLeft(BorderStyle.THIN);
			borderCellStyle.setBorderRight(BorderStyle.THIN);

			borderCellStyle.setTopBorderColor(IndexedColors.BLACK.getIndex());
			borderCellStyle.setBottomBorderColor(IndexedColors.BLACK.getIndex());
			borderCellStyle.setLeftBorderColor(IndexedColors.BLACK.getIndex());
			borderCellStyle.setRightBorderColor(IndexedColors.BLACK.getIndex());

			XSSFFont boldFont = workbook.createFont();
			boldFont.setBold(true);
			XSSFCellStyle headerStyle = workbook.createCellStyle();
			headerStyle.setFont(boldFont);

			int rowNumber = 0;
			XSSFRow headerRow = sheet.createRow(rowNumber++);
			headerRow.createCell(0).setCellValue("Si No.");
			headerRow.createCell(1).setCellValue("ID");
			headerRow.createCell(2).setCellValue("Username");
			headerRow.createCell(3).setCellValue("Email");
			headerRow.createCell(4).setCellValue("Mobile No");
			headerRow.createCell(5).setCellValue("Role");
			headerRow.createCell(6).setCellValue("Enabled");
			headerRow.createCell(7).setCellValue("Created Date");
			headerRow.createCell(8).setCellValue("Created By");
			headerRow.createCell(9).setCellValue("Updated Date");
			headerRow.createCell(10).setCellValue("Modified By");
			headerRow.createCell(11).setCellValue("Current Login Time");
			headerRow.createCell(12).setCellValue("Last Login Time");
			headerRow.createCell(13).setCellValue("Version No");
			headerRow.createCell(14).setCellValue("Authorized By");
			headerRow.createCell(15).setCellValue("Authorized Date");
			headerRow.createCell(16).setCellValue("Authorized Status");

			sheet.setColumnWidth(0, 5 * 256);
			sheet.setColumnWidth(1, 5 * 256);

			for (int i = 0; i < headerRow.getLastCellNum(); i++) {
				headerRow.getCell(i).setCellStyle(headerStyle);
			}
			for (Object[] loginUser : loginUsers) {
				XSSFRow dataRow = sheet.createRow(rowNumber++);
				dataRow.createCell(0).setCellValue(rowNumber - 1);
				dataRow.createCell(1).setCellValue(loginUser[0] != null ? loginUser[0].toString() : "");
				dataRow.createCell(2).setCellValue(loginUser[1] != null ? loginUser[1].toString() : "");
				dataRow.createCell(3).setCellValue(loginUser[2] != null ? loginUser[2].toString() : "");
				dataRow.createCell(4).setCellValue(loginUser[3] != null ? loginUser[3].toString() : "");
				dataRow.createCell(5).setCellValue(loginUser[4] != null ? loginUser[4].toString() : "");
				dataRow.createCell(6).setCellValue(loginUser[5] != null ? loginUser[5].toString() : "");
				dataRow.createCell(7).setCellValue(loginUser[6] != null ? loginUser[6].toString() : "");
				dataRow.getCell(7).setCellStyle(dateCellStyle);
				dataRow.createCell(8).setCellValue(loginUser[16] != null ? loginUser[16].toString() : "");
				dataRow.createCell(9).setCellValue(loginUser[8] != null ? loginUser[8].toString() : "");
				dataRow.getCell(9).setCellStyle(dateCellStyle);
				dataRow.createCell(10).setCellValue(loginUser[17] != null ? loginUser[17].toString() : "");
				dataRow.createCell(11).setCellValue(loginUser[10] != null ? loginUser[10].toString() : "");
				dataRow.getCell(11).setCellStyle(dateCellStyle);
				dataRow.createCell(12).setCellValue(loginUser[11] != null ? loginUser[11].toString() : "");
				dataRow.getCell(12).setCellStyle(dateCellStyle);
				dataRow.createCell(13).setCellValue(loginUser[12] != null ? loginUser[12].toString() : "");
				dataRow.createCell(14).setCellValue(loginUser[18] != null ? loginUser[18].toString() : "");
				dataRow.createCell(15).setCellValue(loginUser[14] != null ? loginUser[14].toString() : "");
				dataRow.getCell(15).setCellStyle(dateCellStyle);
				dataRow.createCell(16).setCellValue(loginUser[15] != null ? loginUser[15].toString() : "");

				int widthUnits = 10 * 256;
				dataRow.getSheet().setColumnWidth(dataRow.getLastCellNum(), widthUnits);

				for (int i = 0; i < dataRow.getLastCellNum(); i++) {
					dataRow.getCell(i).setCellStyle(borderCellStyle);
				}
			}

			workbook.write(response.getOutputStream());
		} catch (IOException e) {
			throw new RuntimeException("Unable to export login users to Excel", e);
		}
	}

	public List<UserRoleDto> getUserRoles(UserRoleRequest userRoleRequest) {
		logger.info("LoginUserService.getUserRoles.Start");

		List<UserRoleMapEntity> UserRoleMapList = userRoleMapRepository
				.findByUserIdAndUserVersionNo(userRoleRequest.getUserId(), userRoleRequest.getVersionNo());

		List<UserRoleDto> userRoleDtoList = new ArrayList<>();
		for (UserRoleMapEntity userRoleMap : UserRoleMapList) {
			UserRoleDto dto = new UserRoleDto();
			dto.setRoleId(userRoleMap.getRoleId());
			dto.setUserId(userRoleMap.getUserId());
			dto.setUserVersionNo(userRoleMap.getUserVersionNo());
			// Need to modify the code
			UserRole userRole = userRoleRepository.findByRoleIdAndActiveStatus(dto.getRoleId(), "Y");
			dto.setRoleName(userRole.getRoleName());
			userRoleDtoList.add(dto);

		}
		logger.info("LoginUserService.getUserRoles.end");
		return userRoleDtoList;

	}

	public List<CbsUserMenuDto> getMenus(UserRoleRequest userRoleRequest) {

		List<CbsUserMenuDto> cbsUserAllMenuList = new ArrayList<>();

		List<UserRoleMapEntity> findByUserIdAndUserVersionNo = userRoleMapRepository
				.findByUserIdAndUserVersionNo(userRoleRequest.getUserId(), userRoleRequest.getVersionNo());

		// get all Role Permission Dto
		for (UserRoleMapEntity userRoleMapEntity : findByUserIdAndUserVersionNo) {
			UserRole findByRoleIdAndActiveStatus = userRoleRepository
					.findByRoleIdAndAuthorizedStatus(userRoleMapEntity.getRoleId(), "A");
			List<CbsUserMenuDto> cbsUserMenuList = menuesRepository.findMenus(userRoleRequest.getUserId(),
					userRoleRequest.getVersionNo(), findByRoleIdAndActiveStatus.getVersionNo(),
					userRoleMapEntity.getRoleId());
			cbsUserAllMenuList.addAll(cbsUserMenuList);

		}

		// Create a HashMap to store merged results
		Map<Long, CbsUserMenuDto> mergedMap = new HashMap<>();

		// Merge the responses based on menuId
		for (CbsUserMenuDto menuDto : cbsUserAllMenuList) {
			Long menuId = menuDto.getMenuId();
			if (mergedMap.containsKey(menuId)) {
				CbsUserMenuDto existingMenu = mergedMap.get(menuId);
				String mergedPermission = mergePermissions(existingMenu.getUserPermission(),
						menuDto.getUserPermission());
				existingMenu.setUserPermission(mergedPermission);
			} else {
				mergedMap.put(menuId, menuDto);
			}
		}

		// Retrieve unique merged results as a list
		List<CbsUserMenuDto> mergedResults = new ArrayList<>(mergedMap.values());

		return mergedResults;
	}

	public String mergePermissions(String existingPermission, String newPermission) {
		if (existingPermission == null || existingPermission.isEmpty()) {
			return newPermission;
		} else if (newPermission == null || newPermission.isEmpty()) {
			return existingPermission;
		} else {
			List<String> existingPermissions = Arrays.asList(existingPermission.split(","));
			List<String> newPermissions = Arrays.asList(newPermission.split(","));
			List<String> mergedPermissions = new ArrayList<>(existingPermissions);

			for (String permission : newPermissions) {
				if (!mergedPermissions.contains(permission)) {
					mergedPermissions.add(permission);
				}
			}

			return String.join(",", mergedPermissions);
		}
	}

	public List<RoleListDto> getroles() {
		logger.info("LoginUserService.getroles.Start");
		List<RoleListDto> roleList = new ArrayList<>();
		for (UserRole roleEntity : userRoleRepository.findByAuthorizedStatus(ApplicationConstants.AUTH_STATUS)) {
			RoleListDto roleListDto = new RoleListDto();
			roleListDto.setRoleId(roleEntity.getRoleId());
			roleListDto.setVersionNo(roleEntity.getVersionNo());
			roleListDto.setActiveStatus(roleEntity.getActiveStatus());
			roleListDto.setRoleName(roleEntity.getRoleName());
			roleListDto.setRoleDesc(roleEntity.getRoleDesc());
			roleList.add(roleListDto);
		}
		logger.info("LoginUserService.getAllRolesList.end");
		return roleList;
	}

}
