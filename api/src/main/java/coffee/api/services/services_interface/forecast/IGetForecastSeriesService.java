package coffee.api.services.services_interface.forecast;

import coffee.api.dto.request.forecast.SearchForecastSeriesRequest;
import coffee.api.dto.response.forecast.GetForecastSeriesResponse;
import java.util.UUID;

public interface IGetForecastSeriesService {
  GetForecastSeriesResponse process(
      SearchForecastSeriesRequest request,
      String currentUserRoleName,
      UUID currentUserShopId,
      UUID currentUserId);
}
