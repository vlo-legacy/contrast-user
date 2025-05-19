package vn.f19.contrast.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.f19.contrast.dto.ResponseDto;
import vn.f19.contrast.service.AuthService;
import vn.f19.contrast.service.SpeedSMSAPI;

@RestController
@RequestMapping("/v1/otp")
public class SendOtp {

    @Autowired
    private SpeedSMSAPI speedSMSAPI;

    @GetMapping("/send")
    public ResponseEntity<String> getCurrentUserInfo() throws Exception {
        //String response = speedSMSAPI.sendSMS("84338192110","122321",5,"f305172c2dc45bb5");
        return ResponseEntity.ok("response") ;
    }


}
