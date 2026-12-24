package com.bss.security.dto.request;

import jakarta.validation.constraints.*;
import org.springframework.web.multipart.MultipartFile;

public class CreateApplicationRequest {

    @NotBlank(message = "Full name is required")
    @Size(max = 150, message = "Full name must not exceed 150 characters")
    private String fullName;

    @NotBlank(message = "Full address is required")
    @Size(max = 500, message = "Full address must not exceed 500 characters")
    private String address;

    @NotBlank(message = "Mobile number is required")
    @Size(min = 10, max = 20, message = "Mobile number must be between 10 and 20 characters")
    private String phone;

    @NotNull(message = "Height in feet is required")
    @Min(value = 4, message = "Height in feet must be between 4 and 7")
    @Max(value = 7, message = "Height in feet must be between 4 and 7")
    private Integer heightFeet;

    @NotNull(message = "Height in inches is required")
    @Min(value = 0, message = "Height in inches must be between 0 and 11")
    @Max(value = 11, message = "Height in inches must be between 0 and 11")
    private Integer heightInches;

    @AssertTrue(message = "You must accept the mandatory declaration before submitting")
    private boolean declarationAccepted;

    private boolean futureRecruitmentConsent = false;

    private MultipartFile photo;

    public CreateApplicationRequest() {
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public Integer getHeightFeet() {
        return heightFeet;
    }

    public void setHeightFeet(Integer heightFeet) {
        this.heightFeet = heightFeet;
    }

    public Integer getHeightInches() {
        return heightInches;
    }

    public void setHeightInches(Integer heightInches) {
        this.heightInches = heightInches;
    }

    public boolean isDeclarationAccepted() {
        return declarationAccepted;
    }

    public void setDeclarationAccepted(boolean declarationAccepted) {
        this.declarationAccepted = declarationAccepted;
    }

    public boolean isFutureRecruitmentConsent() {
        return futureRecruitmentConsent;
    }

    public void setFutureRecruitmentConsent(boolean futureRecruitmentConsent) {
        this.futureRecruitmentConsent = futureRecruitmentConsent;
    }

    public MultipartFile getPhoto() {
        return photo;
    }

    public void setPhoto(MultipartFile photo) {
        this.photo = photo;
    }
}
