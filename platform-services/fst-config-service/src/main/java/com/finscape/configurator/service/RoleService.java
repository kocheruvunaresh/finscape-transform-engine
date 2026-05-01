package com.finscape.configurator.service;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import jakarta.transaction.Transactional;

import org.modelmapper.ModelMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.DefaultTransactionDefinition;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.finscape.configurator.cache.CacheClearTask;
import com.finscape.configurator.utils.ApplicationConstants;
import com.finscape.commonlib.dto.UserRoleListDto;
import com.finscape.commonlib.model.MenuesEntity;
import com.finscape.commonlib.model.RoleMenuMapEntity;
import com.finscape.commonlib.model.RoleMenuMapHistoryEntity;

import com.finscape.commonlib.model.UserRole;
import com.finscape.commonlib.model.UserRoleHistoryEntity;
import com.finscape.commonlib.repository.MenuesRepository;
import com.finscape.commonlib.repository.RoleMenuMapHistoryRepository;
import com.finscape.commonlib.repository.RoleMenuMapRepository;
import com.finscape.commonlib.repository.UserRoleHistroryRepository;
import com.finscape.commonlib.repository.UserRoleMapRepository;
import com.finscape.commonlib.repository.RoleSpecification;
import com.finscape.commonlib.repository.UserRoleRepository;
import com.finscape.commonlib.request.AuthRoleRequest;
import com.finscape.commonlib.request.CreateRoleRequest;
import com.finscape.commonlib.request.GetPermissionByRoleRequest;
import com.finscape.commonlib.request.PermissionList;
import com.finscape.commonlib.request.RolePermissionList;
import com.finscape.commonlib.request.RoleSearch;
import com.finscape.commonlib.request.UpdateRoleRequest;
import com.finscape.commonlib.response.GetPermissionRoleResponse;

@Service
public class RoleService {

	static Logger logger = LoggerFactory.getLogger(RoleService.class);

	@Autowired
	UserRoleRepository userRoleRepository;

	@Autowired
	CacheClearTask cacheClearTask;

	@Autowired
	RoleMenuMapRepository roleMenuMapRepository;

	@Autowired
	UserRoleHistroryRepository userRoleHistroryRepository;

	@Autowired
	PlatformTransactionManager transactionManager;
	
	@Autowired
	RoleMenuMapHistoryRepository roleMenuMapHistoryRepository;
	
	@Autowired
	MenuesRepository menuesRepository;
	
	@Autowired
	UserRoleMapRepository userRoleMapRepository;

	public Map<String, Object> findPaginatedUserList(RoleSearch roleSearch, Pageable paging) {
		ObjectMapper mapper = new ObjectMapper();
		mapper.configure(SerializationFeature.FAIL_ON_EMPTY_BEANS, false);
		mapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

		RoleSpecification spec = new RoleSpecification(roleSearch);
		Page<UserRole> pageResult = null;
		Page<UserRoleListDto> dtos;
		Map<String, Object> response = new HashMap<>();

		try {
			pageResult = userRoleRepository.findAll(spec, paging);
			dtos = pageResult.map(obj -> mapper.convertValue(obj, UserRoleListDto.class));

			response.put("roleDetails", dtos.getContent());
			response.put("currentPage", pageResult.getNumber());
			response.put("totalItems", pageResult.getTotalElements());
			response.put("totalPages", pageResult.getTotalPages());

		} catch (Exception ex) {
			ex.printStackTrace();
		}
		return response;
	}

	@Transactional(rollbackOn = { Exception.class })
	public ResponseEntity<Object> createRole(CreateRoleRequest createRoleRequest) {
		logger.info("RoleService.createRole started");

		ResponseEntity<Object> response = null;
		Long lastId = null;

		try {
			lastId = (userRoleRepository.getNextId() == null ? 0 : userRoleRepository.getNextId()) + 1;

		} catch (Exception ex) {
			logger.error("Unable to fetch user getNextId :", ex);
			List<String> errors = new ArrayList<>();
			errors.add(ex.getMessage());
			response = new ResponseEntity<Object>("{\"status\": \"fail\",\"message\":\"Unable to generate the id.\"}",
					HttpStatus.BAD_REQUEST);
		}

		UserRole userRoleEntity = userRoleRepository.findByRoleNameIgnoreCase(createRoleRequest.getRoleName());
		if (userRoleEntity == null) {
			UserRole userRole = new UserRole();

			userRole.setRoleId(lastId);
			userRole.setVersionNo(1);
			userRole.setRoleName(createRoleRequest.getRoleName());
			userRole.setRoleDesc(createRoleRequest.getRoleDesc());
			userRole.setActiveStatus(ApplicationConstants.ACTIVE_STATUS);
			userRole.setAuthorizedStatus(ApplicationConstants.INIT_STATUS);
			userRole.setCreatedBy(createRoleRequest.getUserId());
			userRole.setCreatedDate(new Date());
			userRole.setPermissions(new ArrayList<>());

			for (RolePermissionList permission : createRoleRequest.getRolePermissionList()) {
				RoleMenuMapEntity rolepermission = new RoleMenuMapEntity();
				rolepermission.setMenuId(permission.getMenuId());
				rolepermission.setRole(userRole);
				rolepermission.setOpPermission(permission.getPermission());
				userRole.getPermissions().add(rolepermission);
			}

			try {
				userRoleRepository.save(userRole);
				cacheClearTask.removeRoleDetailsFromCache();
				response = new ResponseEntity<Object>(
						"{\"status\": \"success\",\"message\":\"Role is added successfully.\"}", new HttpHeaders(),
						HttpStatus.OK);

			} catch (Exception ex) {
				logger.error("Unable to save the Role Details :", ex);
				List<String> errors = new ArrayList<>();
				errors.add(ex.getMessage());
				response = new ResponseEntity<Object>(
						"{\"status\": \"fail\",\"message\":\"Unable to save the Role Details.\"}",
						HttpStatus.BAD_REQUEST);
			}

		} else {

			response = new ResponseEntity<Object>("{\"status\": \"fail\",\"message\":\"Role alredy exist...!\"}",
					new HttpHeaders(), HttpStatus.BAD_REQUEST);
		}
		logger.info("RoleService.createRole Ended");
		return response;

	}

	@Transactional(rollbackOn = { Exception.class })
	public ResponseEntity<Object> updateRole(UpdateRoleRequest updateRoleRequest) {

		logger.info("In RoleService.updateRole()");
		ResponseEntity<Object> resp = null;
		List<UserRole> userRole = null;
		Long roleMapCount = null;
		try {
			userRole = userRoleRepository.findByRoleId(updateRoleRequest.getRoleId());

		} catch (Exception ex) {
			logger.info("Exception in Role(findByRoleId()");
			resp = new ResponseEntity<Object>(
					"{\"status\": \"fail\",\"message\":\"Failed to update the Roel Details...!\"}",
					HttpStatus.BAD_REQUEST);
		}
		
		if (updateRoleRequest.getOperation().equalsIgnoreCase("D")) {
			try {
				roleMapCount = userRoleMapRepository.countByRoleId(updateRoleRequest.getRoleId());

			} catch (Exception ex) {
				logger.info("Exception in Role(findByRoleId()");
				resp = new ResponseEntity<Object>(
						"{\"status\": \"fail\",\"message\":\"Failed to update the Roel Details...!\"}",
						HttpStatus.BAD_REQUEST);
			}

			if (roleMapCount > 0) {

				return new ResponseEntity<Object>(
						"{\"status\": \"fail\",\"message\":\"This Role Id is mapped to Users, hence it cannot be delete.\"}",
						HttpStatus.BAD_REQUEST);
			}
		}

		UserRole newDublicate = new UserRole();
		for (UserRole userRoleEntity : userRole) {
			if (userRoleEntity.getVersionNo() == updateRoleRequest.getVersionNo()) {
				newDublicate.setRoleId(userRoleEntity.getRoleId());
				newDublicate.setVersionNo(userRoleEntity.getVersionNo());
				newDublicate.setRoleName(userRoleEntity.getRoleName());
				newDublicate.setRoleDesc(userRoleEntity.getRoleDesc());
				newDublicate.setModifiedBy(updateRoleRequest.getUserId());
				newDublicate.setUpdatedDate(new Date());
				newDublicate.setAuthorizedBy(userRoleEntity.getAuthorizedBy());
				newDublicate.setAuthorizedDate(userRoleEntity.getAuthorizedDate());
				newDublicate.setAuthorizedStatus(userRoleEntity.getAuthorizedStatus());
				newDublicate.setCreatedBy(userRoleEntity.getCreatedBy());
				newDublicate.setCreatedDate(userRoleEntity.getCreatedDate());

			}
		}

		if (userRole.size() == 1) {
			if (newDublicate.getAuthorizedStatus().equals(ApplicationConstants.INIT_STATUS)) {
				newDublicate.setRoleName(newDublicate.getRoleName());
				newDublicate.setRoleId(updateRoleRequest.getRoleId());
				newDublicate.setRoleDesc(updateRoleRequest.getRoleDesc());
				newDublicate.setActiveStatus(updateRoleRequest.getActiveStatus());
				newDublicate.setPermissions(new ArrayList<>());

				roleMenuMapRepository.deleteByRoleIdAndVersionNo(updateRoleRequest.getRoleId(),
						updateRoleRequest.getVersionNo());

				for (RolePermissionList permission : updateRoleRequest.getRolePermissionList()) {
					RoleMenuMapEntity rolepermission = new RoleMenuMapEntity();
					rolepermission.setMenuId(permission.getMenuId());
					rolepermission.setRole(newDublicate);
					rolepermission.setOpPermission(permission.getPermission());
					newDublicate.getPermissions().add(rolepermission);
				}

				try {
					userRoleRepository.save(newDublicate);
					return new ResponseEntity<Object>(
							"{\"status\": \"success\",\"message\":\"Role Details updated successfull...!\"}",
							new HttpHeaders(), HttpStatus.OK);

				} catch (Exception ex) {

					return new ResponseEntity<Object>(
							"{\"status\": \"fail\",\"message\":\"Failed to update the Static property...!\"}",
							new HttpHeaders(), HttpStatus.BAD_REQUEST);

				}
			} else if (newDublicate.getAuthorizedStatus().equals(ApplicationConstants.REJECT_STATUS)) {
				newDublicate.setRoleName(newDublicate.getRoleName());
				newDublicate.setRoleDesc(updateRoleRequest.getRoleDesc());
				newDublicate.setAuthorizedStatus(ApplicationConstants.INIT_STATUS);
				newDublicate.setModifiedBy(updateRoleRequest.getUserId());
				newDublicate.setUpdatedDate(new Date());
				newDublicate.setAuthorizedBy(0);
				newDublicate.setAuthorizedDate(null);
				newDublicate.setActiveStatus(updateRoleRequest.getActiveStatus());

				try {
					userRoleRepository.save(newDublicate);
					resp = new ResponseEntity<Object>(
							"{\"status\": \"success\",\"message\":\"Role Details updated successfull...!\"}",
							new HttpHeaders(), HttpStatus.OK);
				} catch (Exception ex1) {

					resp = new ResponseEntity<Object>(
							"{\"status\": \"fail\",\"message\":\"Failed to update the Static property......!\"}",
							HttpStatus.BAD_REQUEST);
				}
			} else if (newDublicate.getAuthorizedStatus().equals(ApplicationConstants.AUTH_STATUS)) {
				newDublicate.setRoleName(newDublicate.getRoleName());
				newDublicate.setRoleDesc(updateRoleRequest.getRoleDesc());
				newDublicate.setUpdatedDate(new Date());
				newDublicate.setAuthorizedStatus(ApplicationConstants.INIT_STATUS);
				newDublicate.setCreatedBy(updateRoleRequest.getUserId());
				newDublicate.setCreatedDate(new Date());
				newDublicate.setModifiedBy(updateRoleRequest.getUserId());
				newDublicate.setUpdatedDate(new Date());
				newDublicate.setAuthorizedBy(0);
				newDublicate.setAuthorizedDate(null);
				newDublicate.setVersionNo(updateRoleRequest.getVersionNo() + 1);
				newDublicate.setActiveStatus(updateRoleRequest.getActiveStatus());
				newDublicate.setOperation(updateRoleRequest.getOperation());
				newDublicate.setPermissions(new ArrayList<>());

				for (RolePermissionList permission : updateRoleRequest.getRolePermissionList()) {
					RoleMenuMapEntity rolepermission = new RoleMenuMapEntity();
					rolepermission.setMenuId(permission.getMenuId());
					rolepermission.setRole(newDublicate);
					rolepermission.setOpPermission(permission.getPermission());
					newDublicate.getPermissions().add(rolepermission);
				}

				try {
					cacheClearTask.removeStaticPropertyDetails();

					userRoleRepository.save(newDublicate);
					if ("D".equals(updateRoleRequest.getOperation())) {
						resp = new ResponseEntity<Object>(
								"{\"status\": \"success\",\"message\":\"Role Details Delete operation Intiated successfull...!\"}",
								new HttpHeaders(), HttpStatus.OK);
					} else {
						resp = new ResponseEntity<Object>(
								"{\"status\": \"success\",\"message\":\"Role Details updated successfull...!\"}",
								new HttpHeaders(), HttpStatus.OK);
					}
				} catch (Exception ex1) {

					resp = new ResponseEntity<Object>(
							"{\"status\": \"fail\",\"message\":\"Failed to update the Role Details......!\"}",
							HttpStatus.BAD_REQUEST);
				}
			}

		} else if (userRole.size() == 2) {
			if (newDublicate.getAuthorizedStatus().equals(ApplicationConstants.AUTH_STATUS)) {
				resp = new ResponseEntity<Object>(
						"{\"status\": \"fail\",\"message\":\"This version Static property cannot be modified, as the updated version is pending for authorization.......!\"}",
						HttpStatus.BAD_REQUEST);

			} else if (newDublicate.getAuthorizedStatus().equals(ApplicationConstants.INIT_STATUS)) {
				newDublicate.setRoleName(newDublicate.getRoleName());
				newDublicate.setRoleDesc(updateRoleRequest.getRoleDesc());
				newDublicate.setUpdatedDate(new Date());
				newDublicate.setModifiedBy(updateRoleRequest.getUserId());
				newDublicate.setActiveStatus(updateRoleRequest.getActiveStatus());
				newDublicate.setPermissions(new ArrayList<>());

				roleMenuMapRepository.deleteByRoleIdAndVersionNo(updateRoleRequest.getRoleId(),
						updateRoleRequest.getVersionNo());

				for (RolePermissionList permission : updateRoleRequest.getRolePermissionList()) {
					RoleMenuMapEntity rolepermission = new RoleMenuMapEntity();
					rolepermission.setMenuId(permission.getMenuId());
					rolepermission.setRole(newDublicate);
					rolepermission.setOpPermission(permission.getPermission());
					newDublicate.getPermissions().add(rolepermission);
				}

				try {
					userRoleRepository.save(newDublicate);

					return new ResponseEntity<Object>(
							"{\"status\": \"success\",\"message\":\"Role Details modified successfull..!\"}",
							new HttpHeaders(), HttpStatus.OK);

				} catch (Exception ex3) {

					return new ResponseEntity<Object>(
							"{\"status\": \"fail\",\"message\":\"This operation could not be completed as an error occurred, while saving user details in the database!..!\"}",
							new HttpHeaders(), HttpStatus.BAD_REQUEST);

				}
			}
		} else {

			return new ResponseEntity<Object>(
					"{\"status\": \"fail\",\"message\":\"Role Details and version not found...!\"}", new HttpHeaders(),
					HttpStatus.BAD_REQUEST);

		}
		return resp;

	}

	public ResponseEntity<Object> authorizeRole(AuthRoleRequest authRoleRequest) {
		logger.info("*****RoleService.authorizeRole *****");
		ResponseEntity<Object> resp = null;
		UserRole userRole = null;
		UserRole authStatusRowPresent = null;

		try {
			userRole = userRoleRepository.findByRoleIdAndVersionNo(authRoleRequest.getRoleId(),
					authRoleRequest.getVersionNo());

			if (userRole == null) {
				resp = new ResponseEntity<Object>(
						"{\"status\": \"fail\",\"message\":\"Role Details not found matching with this version No..!\"}",
						HttpStatus.BAD_REQUEST);

			}
		} catch (Exception ex) {
			logger.error("Exception in findByIdAndVersionNo()", ex);

			resp = new ResponseEntity<Object>(
					"{\"status\": \"fail\",\"message\":\"Unable to fetch the Role details..!\"}",
					HttpStatus.BAD_REQUEST);
		}

		if (userRole != null) {
			if (authRoleRequest.getAuthorizedStatus().equalsIgnoreCase(ApplicationConstants.REJECT_STATUS)) {

				try {
					userRole.setAuthorizedBy(authRoleRequest.getUserId());
					userRole.setAuthorizedDate(new Date());
					userRole.setAuthorizedStatus(authRoleRequest.getAuthorizedStatus());
					userRole.setModifiedBy(authRoleRequest.getUserId());
					userRole.setUpdatedDate(new Date());
					userRoleRepository.save(userRole);

					ModelMapper mapper = new ModelMapper();
					UserRoleHistoryEntity roleHistory = mapper.map(userRole, UserRoleHistoryEntity.class);
					cacheClearTask.removeRoleDetailsFromCache();
					userRoleHistroryRepository.save(roleHistory);

					roleMenuMapRepository.deleteByRoleIdAndVersionNo(authRoleRequest.getRoleId(),
							authRoleRequest.getVersionNo());

					userRoleRepository.deleteByRoleIdAndVersionNoAndAuthorizedStatus(authRoleRequest.getRoleId(),
							authRoleRequest.getVersionNo(), ApplicationConstants.REJECT_STATUS);

					resp = new ResponseEntity<Object>(
							"{\"status\": \"success\",\"message\":\"Role rejected successfully...!\"}", HttpStatus.OK);

				} catch (Exception e) {
					resp = new ResponseEntity<Object>(
							"{\"status\": \"fail\",\"message\":\"Failed to reject Role...!\"}", HttpStatus.BAD_REQUEST);

				}
			} else if (userRole.getAuthorizedStatus().equals(ApplicationConstants.AUTH_STATUS)) {

				resp = new ResponseEntity<Object>(
						"{\"status\": \"fail\",\"message\":\"Role Details already authorized.!\"}", new HttpHeaders(),
						HttpStatus.BAD_REQUEST);
			} else {
				try {
					authStatusRowPresent = userRoleRepository.findByRoleIdAndAuthorizedStatus(
							authRoleRequest.getRoleId(), ApplicationConstants.AUTH_STATUS);

				} catch (Exception ex1) {
					logger.error("Exception in findByRoleIdAndAuthorizedStatus()", ex1);
					resp = new ResponseEntity<Object>(
							"{\"status\": \"fail\",\"message\":\"Unable to fetch the Role Details, please contact team...!\"}",
							HttpStatus.BAD_REQUEST);
				}

				userRole.setAuthorizedBy(authRoleRequest.getUserId());
				userRole.setAuthorizedDate(new Date());
				userRole.setAuthorizedStatus(ApplicationConstants.AUTH_STATUS);
				userRole.setModifiedBy(authRoleRequest.getUserId());
				userRole.setUpdatedDate(new Date());

				if (authStatusRowPresent == null) {
					try {
						cacheClearTask.removeRoleDetailsFromCache();
						userRoleRepository.save(userRole);

						resp = new ResponseEntity<Object>(
								"{\"status\": \"success\",\"message\":\"Role  authorized successfull..!\"}",
								new HttpHeaders(), HttpStatus.OK);

					} catch (Exception ex4) {
						logger.error("Unable to save user", ex4);
						resp = new ResponseEntity<Object>(
								"{\"status\": \"fail\",\"message\":\"Role failed to save..!\"}", new HttpHeaders(),
								HttpStatus.BAD_REQUEST);

					}
				} else {
					TransactionStatus transactionStatus = null;
					try {
						DefaultTransactionDefinition def = new DefaultTransactionDefinition();
						def.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRED);
						transactionStatus = transactionManager.getTransaction(def);

						UserRoleHistoryEntity userRoleHistoryEntity = new UserRoleHistoryEntity();
						
						userRoleHistoryEntity.setRoleId(authStatusRowPresent.getRoleId());
						userRoleHistoryEntity.setVersionNo(authStatusRowPresent.getVersionNo());
						userRoleHistoryEntity.setActiveStatus(authStatusRowPresent.getActiveStatus());
						userRoleHistoryEntity.setRoleName(authStatusRowPresent.getRoleName());
						userRoleHistoryEntity.setRoleDesc(authStatusRowPresent.getRoleDesc());
						userRoleHistoryEntity.setAuthorizedBy(authStatusRowPresent.getAuthorizedBy());
						userRoleHistoryEntity.setAuthorizedDate(authStatusRowPresent.getAuthorizedDate());
						userRoleHistoryEntity.setAuthorizedStatus(authStatusRowPresent.getAuthorizedStatus());
						userRoleHistoryEntity.setRemarks(authStatusRowPresent.getRemarks());
						userRoleHistoryEntity.setCreatedBy(authStatusRowPresent.getCreatedBy());
						userRoleHistoryEntity.setCreatedDate(authStatusRowPresent.getCreatedDate());
						userRoleHistoryEntity.setUpdatedDate(authStatusRowPresent.getUpdatedDate());
						userRoleHistoryEntity.setModifiedBy(authStatusRowPresent.getModifiedBy());
						userRoleHistoryEntity.setOperation(authStatusRowPresent.getOperation());
						
						
						try {
							userRole.setModifiedBy(userRole.getModifiedBy());
							userRole.setUpdatedDate(userRole.getUpdatedDate());
							userRoleRepository.save(userRole);
							cacheClearTask.removeRoleDetailsFromCache();
							
							
							List<RoleMenuMapEntity>  roleMenuMapEntity = roleMenuMapRepository.findByRoleIdAndVersionNo(authStatusRowPresent.getRoleId(),
									authStatusRowPresent.getVersionNo());
							
							for (RoleMenuMapEntity permissionList : roleMenuMapEntity) {
								RoleMenuMapHistoryEntity uoleMenuMapHistoryEntity = new RoleMenuMapHistoryEntity();
								uoleMenuMapHistoryEntity.setRoleMenuId(permissionList.getRoleMenuId());
								uoleMenuMapHistoryEntity.setRoleId(permissionList.getRoleId());
								uoleMenuMapHistoryEntity.setVersionNo(permissionList.getVersionNo());
								uoleMenuMapHistoryEntity.setMenuId(permissionList.getMenuId());
								uoleMenuMapHistoryEntity.setOpPermission(permissionList.getOpPermission());
								roleMenuMapHistoryRepository.save(uoleMenuMapHistoryEntity);
							}
							
							userRoleRepository.deleteByRoleIdAndVersionNoAndAuthorizedStatus(
									authStatusRowPresent.getRoleId(), authStatusRowPresent.getVersionNo(),
									ApplicationConstants.AUTH_STATUS);
							if ("D".equalsIgnoreCase(userRole.getOperation())) {
								userRoleRepository.deleteByRoleIdAndVersionNoAndAuthorizedStatus(
										authStatusRowPresent.getRoleId(), authStatusRowPresent.getVersionNo() + 1,
										ApplicationConstants.AUTH_STATUS);
							}

							cacheClearTask.removeRoleDetailsFromCache();
							userRoleHistroryRepository.save(userRoleHistoryEntity);

							transactionManager.commit(transactionStatus);
						} catch (Exception e) {
							e.printStackTrace();
						}
						return new ResponseEntity<Object>(
								"{\"status\": \"success\",\"message\":\"Role authorized successfull..!\"}",
								new HttpHeaders(), HttpStatus.OK);

					} catch (Exception ex2) {
						if (transactionStatus != null) {
							transactionManager.rollback(transactionStatus);
						}
						logger.error("Unable to save holiday", ex2);
						resp = new ResponseEntity<Object>(
								"{\"status\": \"success\",\"message\":\"Role authorized Successfully..!\"}",
								HttpStatus.OK);

					}
				}
			}
		} else {
			resp = new ResponseEntity<Object>("{\"status\": \"fail\",\"message\":\"Role not found..!\"}",
					HttpStatus.BAD_REQUEST);
		}
		return resp;

	}
	
	public GetPermissionRoleResponse getPermissionByRoleId(GetPermissionByRoleRequest getPermissionByRoleRequest ) {
		logger.info("RoleController.getPermissionByRoleId started");
		GetPermissionRoleResponse gerPermissionRoleResponse = new  GetPermissionRoleResponse();
		List<PermissionList> rolePermissionList = new ArrayList<>();
	
		UserRole userRole = userRoleRepository.findByRoleIdAndVersionNo(getPermissionByRoleRequest.getRoleId(), getPermissionByRoleRequest.getVersionNo());
		gerPermissionRoleResponse.setRoleName(userRole.getRoleName());
		gerPermissionRoleResponse.setRoleDesc(userRole.getRoleDesc());
		gerPermissionRoleResponse.setRoleId(userRole.getRoleId());
		gerPermissionRoleResponse.setVersionNo(userRole.getVersionNo());
		
		
		List<RoleMenuMapEntity>  roleMenuMapEntity = roleMenuMapRepository.findByRoleIdAndVersionNo(userRole.getRoleId(), userRole.getVersionNo());
		
		for (RoleMenuMapEntity roleMenuMapList : roleMenuMapEntity) {
		
			PermissionList rolePermission = new PermissionList();
			MenuesEntity menuesEntity = menuesRepository.findByMenuIdAndActiveStatus(roleMenuMapList.getMenuId(), ApplicationConstants.ACTIVE_STATUS);
			if(menuesEntity!=null) {
			rolePermission.setMenuName(menuesEntity.getMenuName());
			rolePermission.setParentMenuId(menuesEntity.getParentMenuId());
			rolePermission.setMenuId((int) roleMenuMapList.getMenuId());
			rolePermission.setPermission(roleMenuMapList.getOpPermission());
			rolePermissionList.add(rolePermission);
			}
		}
	
		gerPermissionRoleResponse.setRolePermissionList(rolePermissionList);
		logger.info("RoleController.getPermissionByRoleId ended");
		return gerPermissionRoleResponse;
	}

}
