package vn.f19.contrast.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import vn.f19.contrast.dto.CreateUserRequest;
import vn.f19.contrast.dto.PaginatedResponse;
import vn.f19.contrast.dto.QueryUserDTO;
import vn.f19.contrast.dto.ResponseDto;
import vn.f19.contrast.dto.UserDTO;
import vn.f19.contrast.service.UserService;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/v1/user")
public class UserController {

	private static final Logger log = LoggerFactory.getLogger(UserController.class);

	@Autowired
	private UserService userService;

	@PostMapping
	public ResponseEntity<ResponseDto> createUser(@RequestBody UserDTO request) {
		log.info("Create user request received");
		ResponseDto response = userService.createUser(request);
		return response.getCode() == 200 
			? ResponseEntity.ok(response)
			: ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
	}
	
	@PostMapping("/register")
	public ResponseEntity<ResponseDto> registerUser(@RequestBody CreateUserRequest request) {
		log.info("Register user request received for phone number: {}", request.getPhoneNumber());
		ResponseDto response = userService.registerUser(request);
		return response.getCode() == 200 
			? ResponseEntity.ok(response)
			: ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
	}

	//@GetMapping("/{userId}")
	public ResponseEntity<ResponseDto> getUser(@PathVariable String userId) {
		log.info("Get user request received for userId: {}", userId);
		ResponseDto response = userService.getUser(userId);
		return response.getCode() == 200 
			? ResponseEntity.ok(response)
			: ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
	}

	//@GetMapping("/getAll")
	public ResponseEntity<ResponseDto> getAllUsers() {
		log.info("Get all users request received");
		ResponseDto response = userService.getAllUsers();
		return response.getCode() == 200 
			? ResponseEntity.ok(response)
			: ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
	}

	//@PostMapping("/search")
	public ResponseEntity<ResponseDto> searchUsers(@RequestBody QueryUserDTO request) {
		log.info("Search users request received");
		ResponseDto response = userService.searchUsersFromDatabase(request);
		return response.getCode() == 200 
			? ResponseEntity.ok(response)
			: ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
	}

	//@PutMapping("/{userId}")
	public ResponseEntity<ResponseDto> updateUser(
			@PathVariable String userId, 
			@RequestBody UserDTO request) {
		log.info("Update user request received for userId: {}", userId);
		ResponseDto response = userService.updateUser(userId, request);
		return response.getCode() == 200 
			? ResponseEntity.ok(response)
			: ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
	}

	//@DeleteMapping("/{userId}")
	public ResponseEntity<ResponseDto> deleteUser(@PathVariable String userId) {
		log.info("Delete user request received for userId: {}", userId);
		ResponseDto response = userService.deleteUser(userId);
		return response.getCode() == 200 
			? ResponseEntity.ok(response)
			: ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
	}

	@GetMapping("/currentUser")
	public ResponseEntity<ResponseDto> getCurrentUserInfo(
			@RequestHeader("Authorization") String authHeader) {
		log.info("Get current user info request received");
		ResponseDto response = userService.getCurrentUserInfoFromDatabase(authHeader);
		return response.getCode() == 200 
			? ResponseEntity.ok(response)
			: ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
	}
}