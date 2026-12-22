package com.jobconnect.security;

import com.jobconnect.entity.Enums.PlanType;
import com.jobconnect.entity.Enums.Role;
import com.jobconnect.entity.User;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

public class UserPrincipal implements UserDetails {

    private final Long id;
    private final String email;
    private final String password;
    private final Role role;
    private final boolean enabled;
    private final boolean emailVerified;
    private final PlanType effectivePlan;
    private final Collection<? extends GrantedAuthority> authorities;

    public UserPrincipal(User user) {
        this.id = user.getId();
        this.email = user.getEmail();
        this.password = user.getPasswordHash() == null ? "" : user.getPasswordHash();
        this.role = user.getRole();
        this.enabled = user.isEnabled();
        this.emailVerified = user.isEmailVerified();
        this.effectivePlan = user.getEffectivePlan();
        this.authorities = List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole().name()));
    }

    public UserPrincipal(Long id, String email, Role role, PlanType effectivePlan) {
        this.id = id;
        this.email = email;
        this.password = "";
        this.role = role;
        this.enabled = true;
        this.emailVerified = true;
        this.effectivePlan = effectivePlan;
        this.authorities = List.of(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }

    public Long getId() { return id; }
    public String getEmail() { return email; }
    public Role getRole() { return role; }
    public boolean isEmailVerified() { return emailVerified; }
    public PlanType getEffectivePlan() { return effectivePlan; }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() { return authorities; }

    @Override
    public String getPassword() { return password; }

    @Override
    public String getUsername() { return email; }

    @Override
    public boolean isAccountNonExpired() { return true; }

    @Override
    public boolean isAccountNonLocked() { return enabled; }

    @Override
    public boolean isCredentialsNonExpired() { return true; }

    @Override
    public boolean isEnabled() { return enabled; }
}
