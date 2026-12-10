package coffee.api.services.services_interface.forecast;

import coffee.api.dto.request.forecast.SearchForecastTrendsRequest;
import coffee.api.dto.response.forecast.GetForecastTrendsResponse;
import java.util.UUID;

public interface IGetForecastTrendsService {
  GetForecastTrendsResponse process(
      SearchForecastTrendsRequest request,
      String currentUserRoleName,
      UUID currentUserShopId,
      UUID currentUserId);
}
