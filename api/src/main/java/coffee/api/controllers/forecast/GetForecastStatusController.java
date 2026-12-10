package coffee.api.controllers.forecast;

import coffee.api.constants.Authority;
import coffee.api.dto.response.forecast.GetForecastStatusResponse;
import coffee.api.security.CustomUserDetail;
import coffee.api.services.services_interface.forecast.IGetForecastStatusService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class GetForecastStatusController {

  private final IGetForecastStatusService getForecastStatusService;

  @GetMapping("forecasts/status")
  @PreAuthorize(Authority.OWNER_OR_MANAGER)
  public GetForecastStatusResponse getForecastStatus(
      @AuthenticationPrincipal CustomUserDetail customUserDetail) {
    return getForecastStatusService.process(customUserDetail.getRoleName());
  }
}
