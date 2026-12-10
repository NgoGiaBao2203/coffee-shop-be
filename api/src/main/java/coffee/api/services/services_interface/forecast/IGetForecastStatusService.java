package coffee.api.services.services_interface.forecast;

import coffee.api.dto.response.forecast.GetForecastStatusResponse;

public interface IGetForecastStatusService {
  GetForecastStatusResponse process(String currentUserRoleName);
}
