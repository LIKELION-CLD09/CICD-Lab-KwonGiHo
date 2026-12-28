package com.liontech.reservation.config;

import com.liontech.reservation.reservation.Reservation;
import com.liontech.reservation.reservation.ReservationRepository;
import com.liontech.reservation.reservation.ReservationStatus;
import com.liontech.reservation.resource.Resource;
import com.liontech.reservation.resource.ResourceRepository;
import com.liontech.reservation.resource.ResourceStatus;
import com.liontech.reservation.user.Role;
import com.liontech.reservation.user.User;
import com.liontech.reservation.user.UserRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** 최초 기동 시 시드 데이터(관리자·일반 직원 계정, 샘플 회의실·장비, 시연용 예약)를 만든다. 이미 있으면 건너뛴다. */
@Slf4j
@Component
@RequiredArgsConstructor
public class DataInitializer implements ApplicationRunner {

    private final UserRepository userRepository;
    private final ResourceRepository resourceRepository;
    private final ReservationRepository reservationRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.seed.admin-email:}")
    private String adminEmail;
    @Value("${app.seed.admin-password:}")
    private String adminPassword;
    @Value("${app.seed.user-email:}")
    private String userEmail;
    @Value("${app.seed.user-password:}")
    private String userPassword;

    @Override
    public void run(ApplicationArguments args) {
        seedUser(adminEmail, adminPassword, "총무 관리자", Role.ADMIN);
        seedUser(userEmail, userPassword, "일반 직원", Role.USER);
        seedResources();
        seedReservations();
    }

    private void seedUser(String email, String password, String name, Role role) {
        if (email.isBlank() || password.isBlank()) {
            log.warn("시드 계정 설정이 비어 있어 {} 계정을 만들지 않습니다.", role);
            return;
        }
        String normalized = email.trim().toLowerCase();
        if (userRepository.existsByEmail(normalized)) {
            return;
        }
        userRepository.save(User.create(normalized, passwordEncoder.encode(password), name, role));
        log.info("시드 계정 생성: {} ({})", normalized, role);
    }

    private void seedResources() {
        if (resourceRepository.count() > 0) {
            return;
        }
        Resource maintenance = Resource.equipment("빔프로젝터-02", "점검 중인 예시 장비", "총무팀 창고",
                "EPSON EB-X06", "PRJ-0002");
        maintenance.changeStatus(ResourceStatus.MAINTENANCE);

        resourceRepository.saveAll(List.of(
                Resource.room("소회의실 A", "4인용 소회의실", "3층 301호", 4, "화이트보드, 모니터"),
                Resource.room("중회의실 B", "10인용 중회의실", "3층 302호", 10, "화이트보드, 빔프로젝터, 화상회의 장비"),
                Resource.room("대회의실 C", "20인용 대회의실", "5층 501호", 20, "빔프로젝터, 마이크, 단상"),
                Resource.equipment("노트북-01", "업무용 노트북", "총무팀 창고", "LG gram 16", "NB-0001"),
                Resource.equipment("노트북-02", "업무용 노트북", "총무팀 창고", "LG gram 16", "NB-0002"),
                Resource.equipment("빔프로젝터-01", "휴대용 빔프로젝터", "총무팀 창고", "EPSON EB-X06", "PRJ-0001"),
                maintenance,
                Resource.equipment("DSLR 카메라-01", "행사 촬영용", "총무팀 창고", "Canon EOS 90D", "CAM-0001"),
                Resource.equipment("테스트 단말기-01", "모바일 앱 테스트용", "개발팀", "Galaxy S24", "DEV-0001"),
                Resource.equipment("회의용 마이크-01", "무선 회의용 마이크", "총무팀 창고", "Jabra Speak 750", "MIC-0001")));
        log.info("시드 자원 생성: 회의실 3개, 장비 7개");
    }

    /**
     * 시연용 예약. 노쇼 현황·예약 현황·승인 대기 화면이 비어 보이지 않도록 과거 이력 몇 건과 승인 대기 1건을 넣는다.
     * 과거 이력은 서비스 규칙(과거 시각 거부)을 거치지 않고 저장소에 직접 넣는다. 처음 기동할 때 예약이 하나도 없을 때만 실행한다.
     */
    private void seedReservations() {
        if (reservationRepository.count() > 0 || userEmail.isBlank()) {
            return;
        }
        User staff = userRepository.findByEmail(userEmail.trim().toLowerCase()).orElse(null);
        if (staff == null) {
            return;
        }
        List<Resource> all = resourceRepository.findAll();
        Resource roomA = find(all, "소회의실 A");
        Resource roomB = find(all, "중회의실 B");
        Resource laptop1 = find(all, "노트북-01");
        Resource laptop2 = find(all, "노트북-02");
        Resource projector = find(all, "빔프로젝터-01");
        if (roomA == null || roomB == null || laptop1 == null || laptop2 == null || projector == null) {
            return;
        }
        LocalDate today = LocalDate.now();

        Reservation noShow1 = Reservation.create(staff, roomA, at(today.minusDays(3), 10), at(today.minusDays(3), 11),
                "주간 팀 회의", ReservationStatus.APPROVED);
        noShow1.markNoShow();
        Reservation noShow2 = Reservation.create(staff, projector, at(today.minusDays(6), 14), at(today.minusDays(6), 16),
                "고객 설명회 준비", ReservationStatus.APPROVED);
        noShow2.markNoShow();
        Reservation done = Reservation.create(staff, roomB, at(today.minusDays(2), 13), at(today.minusDays(2), 15),
                "프로젝트 킥오프", ReservationStatus.APPROVED);
        done.complete();
        Reservation doneLaptop = Reservation.create(staff, laptop1, at(today.minusDays(4), 9), at(today.minusDays(4), 12),
                "외부 출장용 대여", ReservationStatus.APPROVED);
        doneLaptop.complete();
        Reservation pending = Reservation.create(staff, laptop2, at(today.plusDays(3), 14), at(today.plusDays(3), 16),
                "신입 교육용 노트북", ReservationStatus.PENDING);

        reservationRepository.saveAll(List.of(noShow1, noShow2, done, doneLaptop, pending));
        log.info("시연용 예약 생성: 노쇼 2건, 이용 완료 2건, 승인 대기 1건");
    }

    private Resource find(List<Resource> resources, String name) {
        return resources.stream().filter(r -> r.getName().equals(name)).findFirst().orElse(null);
    }

    private LocalDateTime at(LocalDate date, int hour) {
        return date.atTime(hour, 0);
    }
}
