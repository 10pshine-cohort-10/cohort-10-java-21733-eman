package com.example.cms.security;

import com.example.cms.entity.User;
import com.example.cms.repository.UserRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.Collections;

@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    public CustomUserDetailsService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String identifier) throws UsernameNotFoundException {
        String normalized = identifier.trim();
        String lookup = normalized.contains("@") ? normalized.toLowerCase() : normalized;

        User user = userRepository.findByEmailOrPhoneNumber(lookup, lookup)
                .orElseThrow(() -> new UsernameNotFoundException("User not found with identifier: " + identifier));

        return new org.springframework.security.core.userdetails.User(
                user.getLoginIdentifier(),
                user.getPassword(),
                Collections.emptyList()
        );
    }
}