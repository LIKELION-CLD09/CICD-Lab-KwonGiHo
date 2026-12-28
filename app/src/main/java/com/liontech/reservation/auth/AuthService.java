package com.liontech.reservation.auth;

import com.liontech.reservation.auth.dto.LoginRequest;
import com.liontech.reservation.auth.dto.SignupRequest;
import com.liontech.reservation.auth.dto.SignupResponse;
import com.liontech.reservation.auth.dto.TokenResponse;
import com.liontech.reservation.common.ApiException;
import com.liontech.reservation.common.ErrorCode;
import com.liontech.reservation.security.JwtProvider;
import com.liontech.reservation.user.Role;
import com.liontech.reservation.user.User;
import com.liontech.reservation.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtProvider jwtProvider;

    @Transactional
    public SignupResponse signup(SignupRequest request) {
        String email = request.email().trim().toLowerCase();
        if (userRepository.existsByEmail(email)) {
            throw duplicateEmail();
        }
        // 가입 계정은 항상 USER. 요청으로 권한을 지정할 수 없다.
        User user = User.create(email, passwordEncoder.encode(request.password()),
                request.name().trim(), Role.USER);
        try {
            return SignupResponse.from(userRepository.saveAndFlush(user));
        } catch (DataIntegrityViolationException e) {
            throw duplicateEmail();
        }
    }

    @Transactional(readOnly = true)
    public TokenResponse login(LoginRequest request) {
        String email = request.email().trim().toLowerCase();
        User user = userRepository.findByEmail(email)
                .orElseThrow(AuthService::invalidCredentials);
        if (!passwordEncoder.matches(request.password(), user.getPassword())) {
            throw invalidCredentials();
        }
        return TokenResponse.bearer(jwtProvider.createToken(user), user);
    }

    private static ApiException duplicateEmail() {
        return new ApiException(ErrorCode.DUPLICATE_VALUE, "이미 사용 중인 이메일입니다.");
    }

    private static ApiException invalidCredentials() {
        return new ApiException(ErrorCode.UNAUTHORIZED, "이메일 또는 비밀번호가 올바르지 않습니다.");
    }
}
