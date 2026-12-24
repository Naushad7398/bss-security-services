package com.bss.security.dto.response;

import java.time.LocalDate;

public class OnboardingPrefillResponse {

    private Long applicationId;
    private String suggestedEmployeeId;
    private String fullName;
    private String phone;
    private String address;
    private String height;
    private boolean hasPhoto;
    private String photoUrl;
    private String suggestedDesignation;
    private LocalDate suggestedJoiningDate;

    public OnboardingPrefillResponse() {
    }

    public Long getApplicationId() {
        return applicationId;
    }

    public void setApplicationId(Long applicationId) {
        this.applicationId = applicationId;
    }

    public String getSuggestedEmployeeId() {
        return suggestedEmployeeId;
    }

    public void setSuggestedEmployeeId(String suggestedEmployeeId) {
        this.suggestedEmployeeId = suggestedEmployeeId;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public String getHeight() {
        return height;
    }

    public void setHeight(String height) {
        this.height = height;
    }

    public boolean isHasPhoto() {
        return hasPhoto;
    }

    public void setHasPhoto(boolean hasPhoto) {
        this.hasPhoto = hasPhoto;
    }

    public String getPhotoUrl() {
        return photoUrl;
    }

    public void setPhotoUrl(String photoUrl) {
        this.photoUrl = photoUrl;
    }

    public String getSuggestedDesignation() {
        return suggestedDesignation;
    }

    public void setSuggestedDesignation(String suggestedDesignation) {
        this.suggestedDesignation = suggestedDesignation;
    }

    public LocalDate getSuggestedJoiningDate() {
        return suggestedJoiningDate;
    }

    public void setSuggestedJoiningDate(LocalDate suggestedJoiningDate) {
        this.suggestedJoiningDate = suggestedJoiningDate;
    }
}
