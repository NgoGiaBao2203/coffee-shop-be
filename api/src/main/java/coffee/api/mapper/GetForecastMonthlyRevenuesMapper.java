package coffee.api.mapper;

import coffee.api.dto.result.ForecastMonthlyRevenueResult;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface GetForecastMonthlyRevenuesMapper {

  List<ForecastMonthlyRevenueResult> getForecastMonthlyRevenues(
      @Param("forecastRunId") UUID forecastRunId,
      @Param("asOf") LocalDate asOf,
      @Param("shopId") UUID shopId,
      @Param("drinkKey") String drinkKey,
      @Param("currentUserRoleName") String currentUserRoleName,
      @Param("currentUserShopId") UUID currentUserShopId);
}
