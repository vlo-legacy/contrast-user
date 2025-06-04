package vn.f19.contrast.dto.res;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserStatisticsDto {
    private Long totalCustomers;
    private Long totalActiveCustomers;
    private Long totalNewCustomersToday;
} 