package in.jobradar.model;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import java.time.Instant;

public class AlertSubscription {

    private String id;

    @NotBlank(message = "Please enter your first name")
    private String firstName;

    @Email(message = "Please enter a valid email")
    @NotBlank(message = "Please enter a valid email")
    private String email;

    private String roleFocus = "grad";
    private String cadence = "daily";
    private boolean active = true;
    private Instant createdAt = Instant.now();

    public AlertSubscription() {
    }

    public AlertSubscription(String id, String firstName, String email, String roleFocus, String cadence) {
        this.id = id;
        this.firstName = firstName;
        this.email = email;
        this.roleFocus = roleFocus;
        this.cadence = cadence;
        this.active = true;
        this.createdAt = Instant.now();
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getFirstName() {
        return firstName;
    }

    public void setFirstName(String firstName) {
        this.firstName = firstName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getRoleFocus() {
        return roleFocus;
    }

    public void setRoleFocus(String roleFocus) {
        this.roleFocus = roleFocus;
    }

    public String getCadence() {
        return cadence;
    }

    public void setCadence(String cadence) {
        this.cadence = cadence;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}
