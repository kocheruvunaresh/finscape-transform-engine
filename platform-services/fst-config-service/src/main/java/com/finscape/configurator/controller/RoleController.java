package com.finscape.configurator.controller;

import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.finscape.configurator.service.RoleService;
import com.finscape.commonlib.request.AuthRoleRequest;
import com.finscape.commonlib.request.CreateRoleRequest;
import com.finscape.commonlib.request.GetPermissionByRoleRequest;
import com.finscape.commonlib.request.RoleSearch;
import com.finscape.commonlib.request.UpdateRoleRequest;
import com.finscape.commonlib.response.GetPermissionRoleResponse;

@RestController
@RequestMapping("/role")
@CrossOrigin
public class RoleController {

	static Logger logger = LoggerFactory.getLogger(RoleController.class);

	@Autowired
	RoleService roleService;

	@PostMapping("/getallrole")
	public Map<String, Object> findPaginatedUserList(@RequestBody RoleSearch roleSearch) {
		logger.info("RoleController.findPaginatedUserList started");
		Pageable paging = PageRequest.of(roleSearch.getPage(), roleSearch.getSize());
		return roleService.findPaginatedUserList(roleSearch, paging);
	}

	@PostMapping(value = "/add", produces = "application/json")
	public ResponseEntity<Object> createRole(@RequestBody CreateRoleRequest createRoleRequest) {
		logger.info("RoleController.createRole started");
		return roleService.createRole(createRoleRequest);
	}

	@PostMapping(value = "/update", produces = "application/json")
	public ResponseEntity<Object> updateRole(@RequestBody UpdateRoleRequest updateRoleRequest) {
		return roleService.updateRole(updateRoleRequest);
	}

	@PostMapping(value = "/authorize", produces = "application/json")
	public ResponseEntity<Object> authorizeRole(@RequestBody AuthRoleRequest authRoleRequest) {
		return roleService.authorizeRole(authRoleRequest);
	}
	
	@PostMapping(value = "/getpermission", produces = "application/json")
	public GetPermissionRoleResponse getPermissionByRoleId(@RequestBody GetPermissionByRoleRequest getPermissionByRoleRequest ) {
		logger.info("RoleController.getPermissionByRoleId started");
		return roleService.getPermissionByRoleId(getPermissionByRoleRequest);
	}

}
