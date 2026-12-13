package com.dti.registration.network;

import com.dti.registration.model.Applicant;
import com.dti.registration.model.User;
import com.dti.registration.service.AuthService;
import com.dti.registration.service.ValidationException;

import java.time.LocalDate;

/**
 * {@link AuthService} implementation that talks to a {@code DTIServer}
 * instead of a local database. Same interface, same friendly exceptions —
 * the UI cannot tell the difference (that is the point of the interface).
 */
public class RemoteAuthService implements AuthService {

    private final DTIClient client;

    public RemoteAuthService(DTIClient client) {
        this.client = client;
    }

    @Override
    public Applicant registerApplicant(String username, String rawPassword,
                                       String fullName, String residentialAddress, LocalDate birthDate,
                                       String citizenship, String tin) {
        Request request = new Request(RequestType.REGISTER_APPLICANT)
                .setUsername(username).setPassword(rawPassword)
                .setFullName(fullName).setResidentialAddress(residentialAddress)
                .setBirthDate(birthDate).setCitizenship(citizenship).setTin(tin);
        Response response = DTIClient.requireSuccess(client.send(request));
        return (Applicant) response.getPayload();
    }

    @Override
    public User login(String username, String rawPassword) {
        Request request = new Request(RequestType.LOGIN)
                .setUsername(username).setPassword(rawPassword);
        // On success the client stores the session token from this response.
        Response response = DTIClient.requireSuccess(client.send(request));
        return (User) response.getPayload();
    }

    @Override
    public void logout(User user) {
        try {
            client.send(new Request(RequestType.LOGOUT));
        } catch (ValidationException ignored) {
            // Even if the server logout request fails, locally we still log out.
        } finally {
            client.setSessionToken(null);
        }
    }

    @Override
    public User findByUsername(String username) {
        Request request = new Request(RequestType.FIND_USER).setUsername(username);
        Response response = DTIClient.requireSuccess(client.send(request));
        return (User) response.getPayload();   // may be null
    }

    @Override
    public boolean isUsernameTaken(String username) {
        return findByUsername(username) != null;
    }
}
