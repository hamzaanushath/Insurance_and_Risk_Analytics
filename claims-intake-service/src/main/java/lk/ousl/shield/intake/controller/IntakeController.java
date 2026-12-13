package lk.ousl.shield.intake.controller;

import lk.ousl.shield.intake.dto.ClaimAcceptedResponse;
import lk.ousl.shield.intake.model.AcceptedClaim;
import lk.ousl.shield.intake.service.IntakeService;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
public class IntakeController {

    private final IntakeService intake;

    public IntakeController(IntakeService intake) {
        this.intake = intake;
    }

    @PostMapping(value = "/api/claims", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.ACCEPTED)
    public ClaimAcceptedResponse submit(@RequestParam String policyNumber, @RequestParam("photo") MultipartFile photo) throws java.io.IOException {
        AcceptedClaim accepted = intake.submit(policyNumber, photo.getBytes(), photo.getContentType());
        return new ClaimAcceptedResponse(accepted.claimId(), accepted.claimNumber(), accepted.status(), accepted.submittedAt(), accepted.imageUrl());
    }
}
