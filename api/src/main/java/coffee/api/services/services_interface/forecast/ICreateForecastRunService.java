package coffee.api.services.services_interface.forecast;

import coffee.api.dto.result.AiForecastRunResult;

public interface ICreateForecastRunService {
  AiForecastRunResult process(String currentUserRoleName);
}
