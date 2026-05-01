package com.finscape.configurator.controller;

import java.util.Date;
import java.util.List;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.finscape.configurator.cache.CacheClearTask;
import com.finscape.configurator.exception.RecordNotFoundException;
import com.finscape.configurator.service.ChannelOperationService;
import com.finscape.commonlib.model.ChannelOperation;

@RestController
@RequestMapping("/channeloperation")
@CrossOrigin
public class ChannelOperationController {

	@Autowired
	ChannelOperationService channelOperationService;

	@Autowired
	CacheClearTask cacheClearTask;

	@PostMapping
	public ResponseEntity<String> saveChannelOperation(@RequestBody ChannelOperation channelOperation) {
		try {
			if (channelOperation != null && channelOperation.getId() == null) {
				channelOperation.setId(UUID.randomUUID().toString());
				channelOperation.setApiKey(UUID.randomUUID().toString());
			}

			ChannelOperation channOperation = channelOperationService.saveChannelOperation(channelOperation);
			cacheClearTask.removeChannelDetails();
			ObjectMapper objectMapper = new ObjectMapper();
			return new ResponseEntity<String>(objectMapper.writeValueAsString(channOperation), new HttpHeaders(),
					HttpStatus.OK);
		} catch (Exception e) {
			String errorMessage = e.getMessage();
			if (errorMessage != null) {
				int indexPos = e.getMessage().indexOf("Detail");
				if (indexPos >= 0) {
					errorMessage = e.getMessage().substring(indexPos, e.getMessage().length());
				}
			}
			return new ResponseEntity<String>("{\"status\": \"failure\", \"message\":\"" + errorMessage + "\"}",
					new HttpHeaders(), HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	@PostMapping("/saveAll")
	public ResponseEntity<List<ChannelOperation>> saveAllChannelOperations(
			@RequestBody List<ChannelOperation> channelOperations) throws RecordNotFoundException {

		for (ChannelOperation channelOperation : channelOperations) {
			if (channelOperation != null && channelOperation.getId() == null) {
				channelOperation.setId(UUID.randomUUID().toString());
				channelOperation.setApiKey(UUID.randomUUID().toString());
				channelOperation.setCreatedBy(channelOperation.getChannel().getCreatedBy());
				channelOperation.setCreatedDate(new Date());
				channelOperation.setModifiedBy(channelOperation.getChannel().getModifiedBy());
				channelOperation.setUpdatedDate(new Date());

			} else if (channelOperation != null && channelOperation.getId() != null
					&& channelOperation.getApiKey() == null) {
				channelOperation.setApiKey(UUID.randomUUID().toString());
				channelOperation.setCreatedBy(channelOperation.getChannel().getCreatedBy());
				channelOperation.setCreatedDate(new Date());
				channelOperation.setModifiedBy(channelOperation.getChannel().getModifiedBy());
				channelOperation.setUpdatedDate(new Date());
			}
			else if (channelOperation != null && channelOperation.getId() != null
					&& channelOperation.getApiKey()!= null) {
				channelOperation.setId(UUID.randomUUID().toString());
				channelOperation.setApiKey(channelOperation.getApiKey());
				channelOperation.setCreatedBy(channelOperation.getChannel().getCreatedBy());
				channelOperation.setCreatedDate(new Date());
				channelOperation.setModifiedBy(channelOperation.getChannel().getModifiedBy());
				channelOperation.setUpdatedDate(new Date());
				channelOperation.setVersionNo(channelOperation.getVersionNo());
			}
		}
		cacheClearTask.removeChannelDetails();

		List<ChannelOperation> operations = channelOperationService.saveAllChannelOperations(channelOperations);
		return new ResponseEntity<List<ChannelOperation>>(operations, new HttpHeaders(), HttpStatus.OK);
	}

	@GetMapping("/{id}")
	public ResponseEntity<ChannelOperation> getChannelOperation(@PathVariable("id") String operationId)
			throws RecordNotFoundException {
		ChannelOperation channelOperation = channelOperationService.getChannelOperation(operationId);
		return new ResponseEntity<ChannelOperation>(channelOperation, new HttpHeaders(), HttpStatus.OK);
	}

	@DeleteMapping("/{id}")
	public ResponseEntity<String> deleteChannelOperation(@PathVariable("id") String operationId)
			throws RecordNotFoundException {
		try {
			channelOperationService.deleteChannelOperation(operationId);
			cacheClearTask.removeChannelDetails();
			return new ResponseEntity<String>(
					"{\"status\": \"success\", \"message\":\"Channel and API mapping deleted successfully.\"}",
					new HttpHeaders(), HttpStatus.OK);
		} catch (Exception e) {
			return new ResponseEntity<String>("{\"status\": \"failure\", \"message\":\"Invalid data.\"}",
					new HttpHeaders(), HttpStatus.BAD_REQUEST);
		}
	}

}
