package vn.f19.contrast.service.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.f19.contrast.dto.ResponseDto;
import vn.f19.contrast.dto.res.UserStatisticsDto;
import vn.f19.contrast.repository.UserRepository;
import vn.f19.contrast.service.UserStatisticsService;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneOffset;

@Service
@RequiredArgsConstructor
public class UserStatisticsServiceImpl implements UserStatisticsService {
    private final UserRepository userRepository;

    @Override
    @Transactional(readOnly = true)
    public ResponseDto getStatistics() {
        // Get total customers
        Long totalCustomers = userRepository.countByRole("CUSTOMER");
        
        // Get active customers (customers who have been created within last 30 days)
        LocalDateTime thirtyDaysAgo = LocalDateTime.now().minusDays(30);
        Long thirtyDaysAgoMillis = thirtyDaysAgo.toInstant(ZoneOffset.UTC).toEpochMilli();
        Long totalActiveCustomers = userRepository.countByRoleAndLastLoginDateAfter("CUSTOMER", thirtyDaysAgoMillis);
        
        // Get new customers today
        LocalDateTime startOfDay = LocalDateTime.now().with(LocalTime.MIN);
        Long startOfDayMillis = startOfDay.toInstant(ZoneOffset.UTC).toEpochMilli();
        Long totalNewCustomersToday = userRepository.countByRoleAndCreatedDateAfter("CUSTOMER", startOfDayMillis);
        
        UserStatisticsDto statistics = new UserStatisticsDto(
            totalCustomers,
            totalActiveCustomers,
            totalNewCustomersToday
        );
        
        return new ResponseDto(statistics);
    }
} 