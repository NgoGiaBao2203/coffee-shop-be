package coffee.api.mapper;

import coffee.api.dto.result.ForecastPointResult;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface GetForecastSeriesMapper {

  List<ForecastPointResult> getForecastSeries(
      @Param("forecastRunId") UUID forecastRunId,
      @Param("asOf") LocalDate asOf,
      @Param("shopId") UUID shopId,
      @Param("itemKey") String itemKey,
      @Param("currentUserRoleName") String currentUserRoleName,
      @Param("currentUserShopId") UUID currentUserShopId);
}
