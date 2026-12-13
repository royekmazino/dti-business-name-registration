package com.dti.registration.network;

import com.dti.registration.model.PaymentMethod;
import com.dti.registration.model.TerritorialScope;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * One client → server message, sent as a serialized object over a TCP socket.
 *
 * <p>Deliberately a simple "bag of fields" DTO (data transfer object):
 * {@code type} says which operation, the other fields carry its inputs.
 * Fields that an operation does not need simply stay {@code null}.
 * The client fills in the session token automatically (see {@code DTIClient});
 * identity-sensitive operations (submit/pay/review) are executed by the
 * server for the user identified by that token — never for a user named
 * by the client — which is what makes the role checks trustworthy.</p>
 */
public class Request implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private final RequestType type;
    private String sessionToken;

    // Auth / registration inputs
    private String username;
    private String password;
    private String fullName;
    private String residentialAddress;
    private LocalDate birthDate;
    private String citizenship;
    private String tin;

    // Application inputs
    private BusinessKind businessKind;
    private String businessAddress;
    private String businessActivity;
    private TerritorialScope territorialScope;
    private List<String> proposedNames;
    private String applicationId;
    private String nameToCheck;
    private String excludeApplicationId;

    // Payment / review inputs
    private PaymentMethod paymentMethod;
    private String approvedName;
    private String reason;

    public Request(RequestType type) {
        this.type = type;
    }

    // ----- Fluent setters (return this, so remote services can chain) -----

    public Request setSessionToken(String sessionToken) { this.sessionToken = sessionToken; return this; }
    public Request setUsername(String username) { this.username = username; return this; }
    public Request setPassword(String password) { this.password = password; return this; }
    public Request setFullName(String fullName) { this.fullName = fullName; return this; }
    public Request setResidentialAddress(String residentialAddress) { this.residentialAddress = residentialAddress; return this; }
    public Request setBirthDate(LocalDate birthDate) { this.birthDate = birthDate; return this; }
    public Request setCitizenship(String citizenship) { this.citizenship = citizenship; return this; }
    public Request setTin(String tin) { this.tin = tin; return this; }
    public Request setBusinessKind(BusinessKind businessKind) { this.businessKind = businessKind; return this; }
    public Request setBusinessAddress(String businessAddress) { this.businessAddress = businessAddress; return this; }
    public Request setBusinessActivity(String businessActivity) { this.businessActivity = businessActivity; return this; }
    public Request setTerritorialScope(TerritorialScope territorialScope) { this.territorialScope = territorialScope; return this; }
    public Request setProposedNames(List<String> names) {
        this.proposedNames = names == null ? null : new ArrayList<>(names);
        return this;
    }
    public Request setApplicationId(String applicationId) { this.applicationId = applicationId; return this; }
    public Request setNameToCheck(String nameToCheck) { this.nameToCheck = nameToCheck; return this; }
    public Request setExcludeApplicationId(String excludeApplicationId) { this.excludeApplicationId = excludeApplicationId; return this; }
    public Request setPaymentMethod(PaymentMethod paymentMethod) { this.paymentMethod = paymentMethod; return this; }
    public Request setApprovedName(String approvedName) { this.approvedName = approvedName; return this; }
    public Request setReason(String reason) { this.reason = reason; return this; }

    // ----- Getters used by DTIServer -----

    public RequestType getType() { return type; }
    public String getSessionToken() { return sessionToken; }
    public String getUsername() { return username; }
    public String getPassword() { return password; }
    public String getFullName() { return fullName; }
    public String getResidentialAddress() { return residentialAddress; }
    public LocalDate getBirthDate() { return birthDate; }
    public String getCitizenship() { return citizenship; }
    public String getTin() { return tin; }
    public BusinessKind getBusinessKind() { return businessKind; }
    public String getBusinessAddress() { return businessAddress; }
    public String getBusinessActivity() { return businessActivity; }
    public TerritorialScope getTerritorialScope() { return territorialScope; }
    public List<String> getProposedNames() { return proposedNames; }
    public String getApplicationId() { return applicationId; }
    public String getNameToCheck() { return nameToCheck; }
    public String getExcludeApplicationId() { return excludeApplicationId; }
    public PaymentMethod getPaymentMethod() { return paymentMethod; }
    public String getApprovedName() { return approvedName; }
    public String getReason() { return reason; }
}
