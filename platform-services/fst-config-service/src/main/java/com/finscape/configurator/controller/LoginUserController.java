package com.finscape.configurator.controller;

import java.io.IOException;
import java.util.List;
import java.util.Map;

import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.finscape.configurator.response.LoginResponse;
import com.finscape.configurator.service.LoginUserService;
import com.finscape.commonlib.dto.CbsUserMenuDto;
import com.finscape.commonlib.dto.LogInUserEntityDto;
import com.finscape.commonlib.dto.RoleListDto;
import com.finscape.commonlib.dto.UserRoleDto;
import com.finscape.commonlib.model.LoginUserEntity;
import com.finscape.commonlib.request.BaseReq;
import com.finscape.commonlib.request.ChangePasswordRequest;
import com.finscape.commonlib.request.LoginRequest;
import com.finscape.commonlib.request.LoginUserRequest;
import com.finscape.commonlib.request.LoginUserSearch;
import com.finscape.commonlib.request.UserRoleRequest;

@RestController
@RequestMapping("/user")
@CrossOrigin
public class LoginUserController {

	static Logger logger = LoggerFactory.getLogger(LoginUserController.class);

	@Autowired
	private LoginUserService userService;

//	@GetMapping
//	public Object getAllUser(@RequestHeader HttpHeaders requestHeader) {
//		List<UserInfo> userInfos = userService.getAllActiveUserInfo();
//		if (userInfos == null || userInfos.isEmpty()) {
//			return new ResponseEntity<Void>(HttpStatus.NO_CONTENT);
//		}
//		return userInfos;
//	}
	@GetMapping
	public Map<String, Object> findPaginatedUserList(@ModelAttribute LoginUserSearch loginUserSearch) {
		Pageable paging = PageRequest.of(loginUserSearch.getPage(), loginUserSearch.getSize());
		return userService.findPaginatedUserList(loginUserSearch, paging);
	}

	@PostMapping(value = "/changePassword", produces = MediaType.APPLICATION_JSON_VALUE)
	public ResponseEntity<Object> changePassword(@RequestBody ChangePasswordRequest changePasswordRequest) {
		return userService.changePassword(changePasswordRequest);
	}

	@DeleteMapping("/{id}/{userId}/{versionNo}")
	public ResponseEntity<Object> deleteUser(@PathVariable("id") Integer id, @PathVariable("userId") Integer userId,
			@PathVariable("versionNo") Integer versionNo) {
		return userService.deleteUser(id, userId, versionNo);
	}

	@GetMapping("/{id}")
	public ResponseEntity<LoginUserEntity> getUserById(@PathVariable Integer id) {
		LoginUserEntity loginUserEntity = userService.getUserInfoById(id);
		if (loginUserEntity == null) {
			return new ResponseEntity<>(HttpStatus.NO_CONTENT);
		}
		return new ResponseEntity<>(loginUserEntity, HttpStatus.OK);
	}

	@PostMapping(value = "/passwordreset", produces = MediaType.APPLICATION_JSON_VALUE)
	public ResponseEntity<Object> passwordReset(@RequestBody LoginUserRequest userRecord) {
		LoginUserEntity existingUser = userService.findByUserNameAndEmail(userRecord);
		ResponseEntity<Object> resp = null;
		if (existingUser == null) {
			resp = new ResponseEntity<Object>("{\"status\": \"fail\",\"message\":\"Please enter valid Email/UserId\"}",
					new HttpHeaders(), HttpStatus.INTERNAL_SERVER_ERROR);
		} else {
			resp = userService.passwordReset(existingUser);
		}
		return resp;
	}

	@PostMapping(value = "/login", produces = MediaType.APPLICATION_JSON_VALUE)
	public LoginResponse login(@Valid @RequestBody LoginRequest loginReq) throws Exception {
		logger.debug("*** Login Method Invoked ***");
		return userService.login(loginReq);
	}

	/*
	 * @GetMapping("/getroles") public List<UserRole> getroles() {
	 * logger.debug("*** getroles Method Invoked ***"); return
	 * userService.getroles(); }
	 */

	@PostMapping("/getroles")
	public List<RoleListDto> getroles(@RequestBody BaseReq baseReq) {
		logger.debug("*** getroles Method Invoked ***");
		return userService.getroles();
	}

	@GetMapping("/userdetails")
	public LogInUserEntityDto userdetails(@ModelAttribute LoginUserRequest loginUserRequest) {
		logger.debug("*** userdetails Method Invoked ***");
		return userService.userdetails(loginUserRequest);
	}

	@PostMapping(value = "/signup", produces = MediaType.APPLICATION_JSON_VALUE)
	public ResponseEntity<Object> signup(@RequestBody LoginUserRequest userRecord) {
		List<LoginUserEntity> existingUser = userService.getUserInfoByEmail(userRecord.getEmail());
		ResponseEntity<Object> resp = null;
		if (existingUser.isEmpty()) {
			LoginUserEntity existingUser1 = userService.getUserInfoByUserName(userRecord.getUserName());
			if (existingUser1 == null) {
				resp = userService.addUser(userRecord);
			} else {
				resp = new ResponseEntity<Object>(
						"{\"status\": \"fail\",\"message\":\"Username already exists. Please use another username.\"}",
						new HttpHeaders(), HttpStatus.INTERNAL_SERVER_ERROR);
			}
		} else {
			resp = new ResponseEntity<Object>(
					"{\"status\": \"fail\",\"message\":\"EmailId already exists. Please use another EmailId.\"}",
					new HttpHeaders(), HttpStatus.INTERNAL_SERVER_ERROR);
		}
		return resp;
	}

	@PostMapping(value = "/authorize", produces = MediaType.APPLICATION_JSON_VALUE)
	public ResponseEntity<Object> authorizeUser(@RequestBody LoginUserRequest userRecord) {
		return userService.authorizeUser(userRecord);
	}

	@PostMapping(value = "/update", produces = MediaType.APPLICATION_JSON_VALUE)
	public ResponseEntity<Object> updateUserDetails(@RequestBody LoginUserRequest userRecord) {
		return userService.updateUserDetails(userRecord);
	}

	@GetMapping(value = "/download")
	public void exportToExcel(HttpServletResponse response) throws IOException {
		userService.exportUserExcel(response);
	}

	@PostMapping(value = "/getuserrole", produces = MediaType.APPLICATION_JSON_VALUE)
	public List<UserRoleDto> getUserRoles(@RequestBody UserRoleRequest userRoleRequest) {

		logger.info("LoginUserController.updateUserDetails started");
		return userService.getUserRoles(userRoleRequest);
	}

	@PostMapping(value = "/getMenus", produces = MediaType.APPLICATION_JSON_VALUE)
	public List<CbsUserMenuDto> getMenus(@RequestBody UserRoleRequest userRoleRequest) {
		return userService.getMenus(userRoleRequest);
	}

}
