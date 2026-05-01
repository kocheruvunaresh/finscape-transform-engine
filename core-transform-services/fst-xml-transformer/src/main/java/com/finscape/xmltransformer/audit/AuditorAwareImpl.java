package com.finscape.xmltransformer.audit;

import org.springframework.data.domain.AuditorAware;

import java.util.Optional;

public class AuditorAwareImpl implements AuditorAware<String> {

    public Optional<String> getCurrentAuditor() {
        return Optional.of("FinscapeAdmin");
    }
}

//------------------ Use below code for spring security --------------------------

/*
 * class SpringSecurityAuditorAware implements AuditorAware<User> {
 *
 * public User getCurrentAuditor() {
 *
 * Authentication authentication =
 * SecurityContextHolder.getContext().getAuthentication();
 *
 * if (authentication == null || !authentication.isAuthenticated()) { return
 * null; }
 *
 * return ((MyUserDetails) authentication.getPrincipal()).getUser(); } }
 */