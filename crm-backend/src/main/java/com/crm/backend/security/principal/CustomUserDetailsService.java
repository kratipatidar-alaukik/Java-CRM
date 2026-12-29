package com.crm.backend.security.principal;

import com.crm.backend.modules.module01_auth_user_management.entity.User;
import com.crm.backend.modules.module01_auth_user_management.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {

    private static final long CACHE_TTL_MS = 30_000L;
    private static final int MAX_CACHE_SIZE = 2_000;

    private final UserRepository userRepository;
    private static final Map<String, CachedUserDetails> CACHE = new ConcurrentHashMap<>();

    @Override
    @Transactional(readOnly = true)
    public CustomUserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        String key = normalizeEmail(email);
        CachedUserDetails cached = CACHE.get(key);
        long now = System.currentTimeMillis();
        if (cached != null && cached.expiresAtMillis() > now) {
            return cached.details();
        }
        return reloadAndCache(key, now);
    }

    /**
     * Fast-path lookup used by JWT filter: bypasses cache if tokenVersion changed.
     */
    @Transactional(readOnly = true)
    public CustomUserDetails loadUserByUsername(String email, Integer expectedTokenVersion) throws UsernameNotFoundException {
        String key = normalizeEmail(email);
        CachedUserDetails cached = CACHE.get(key);
        long now = System.currentTimeMillis();
        if (cached != null && cached.expiresAtMillis() > now
                && (expectedTokenVersion == null || expectedTokenVersion.equals(cached.details().getTokenVersion()))) {
            return cached.details();
        }
        return reloadAndCache(key, now);
    }

    public static void invalidate(String email) {
        if (email != null && !email.isBlank()) {
            CACHE.remove(normalizeEmail(email));
        }
    }

    public static void invalidateAll() {
        CACHE.clear();
    }

    private CustomUserDetails reloadAndCache(String normalizedEmail, long now) {
        User user = userRepository.findByEmailWithAuthDetails(normalizedEmail)
                .orElseThrow(() -> new UsernameNotFoundException("User not found with email: " + normalizedEmail));
        CustomUserDetails details = CustomUserDetails.from(user);
        if (CACHE.size() >= MAX_CACHE_SIZE) {
            CACHE.clear();
        }
        CACHE.put(normalizedEmail, new CachedUserDetails(details, now + CACHE_TTL_MS));
        return details;
    }

    private static String normalizeEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }

    private record CachedUserDetails(CustomUserDetails details, long expiresAtMillis) {}
}