package com.bbmp.suggestionbox.security;

import com.bbmp.suggestionbox.entity.User;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.Collections;

public class UserPrincipal implements UserDetails {

    private final Long id;
    private final String mobileNumber;
    private final String email;
    private final String password;
    private final User.Role role;
    private final Collection<? extends GrantedAuthority> authorities;

    public UserPrincipal(Long id, String mobileNumber, String email, String password, User.Role role,
                         Collection<? extends GrantedAuthority> authorities) {
        this.id = id;
        this.mobileNumber = mobileNumber;
        this.email = email;
        this.password = password;
        this.role = role;
        this.authorities = authorities;
    }

    public static UserPrincipal create(User user) {
        GrantedAuthority authority = new SimpleGrantedAuthority("ROLE_" + user.getRole().name());
        return new UserPrincipal(
                user.getId(),
                user.getMobileNumber(),
                user.getEmail(),
                user.getPasswordHash(),
                user.getRole(),
                Collections.singletonList(authority)
        );
    }

    public Long getId() { return id; }
    public String getMobileNumber() { return mobileNumber; }
    public String getEmail() { return email; }
    public User.Role getRole() { return role; }

    @Override
    public String getUsername() {
        return mobileNumber != null ? mobileNumber : email;
    }

    @Override
    public String getPassword() {
        return password != null ? password : "";
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return authorities;
    }

    @Override
    public boolean isAccountNonExpired() { return true; }

    @Override
    public boolean isAccountNonLocked() { return true; }

    @Override
    public boolean isCredentialsNonExpired() { return true; }

    @Override
    public boolean isEnabled() { return true; }
}
