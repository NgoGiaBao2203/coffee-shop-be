package coffee.api.mapper;

import coffee.api.dto.result.ForecastTrendResult;
import java.util.List;
import java.util.UUID;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface GetForecastTrendsMapper {

  List<ForecastTrendResult> getForecastTrendsFiltered(
      @Param("forecastRunId") UUID forecastRunId,
      @Param("shopId") UUID shopId,
      @Param("trend") String trend,
      @Param("search") String search,
      @Param("sortBy") String sortBy,
      @Param("sortDirection") String sortDirection,
      @Param("size") int size,
      @Param("offset") int offset,
      @Param("currentUserRoleName") String currentUserRoleName,
      @Param("currentUserShopId") UUID currentUserShopId);

  long countForecastTrendsFiltered(
      @Param("forecastRunId") UUID forecastRunId,
      @Param("shopId") UUID shopId,
      @Param("trend") String trend,
      @Param("search") String search,
      @Param("currentUserRoleName") String currentUserRoleName,
      @Param("currentUserShopId") UUID currentUserShopId);
}
