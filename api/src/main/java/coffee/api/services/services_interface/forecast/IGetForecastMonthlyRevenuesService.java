package coffee.api.services.services_interface.forecast;

import coffee.api.dto.request.forecast.SearchForecastMonthlyRevenuesRequest;
import coffee.api.dto.response.forecast.GetForecastMonthlyRevenuesResponse;
import java.util.UUID;

public interface IGetForecastMonthlyRevenuesService {
  GetForecastMonthlyRevenuesResponse process(
      SearchForecastMonthlyRevenuesRequest request,
      String currentUserRoleName,
      UUID currentUserShopId,
      UUID currentUserId);
}
