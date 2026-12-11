package coffee.api.controllers.forecast;

import coffee.api.constants.Authority;
import coffee.api.dto.request.forecast.SearchForecastMonthlyRevenuesRequest;
import coffee.api.dto.response.forecast.GetForecastMonthlyRevenuesResponse;
import coffee.api.security.CustomUserDetail;
import coffee.api.services.services_interface.forecast.IGetForecastMonthlyRevenuesService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class GetForecastMonthlyRevenuesController {

  private final IGetForecastMonthlyRevenuesService getForecastMonthlyRevenuesService;

  @PostMapping("forecasts/monthly-revenues")
  @PreAuthorize(Authority.OWNER_OR_MANAGER)
  public GetForecastMonthlyRevenuesResponse getForecastMonthlyRevenues(
      @AuthenticationPrincipal CustomUserDetail customUserDetail,
      @RequestBody @Valid SearchForecastMonthlyRevenuesRequest request) {
    return getForecastMonthlyRevenuesService.process(
        request,
        customUserDetail.getRoleName(),
        customUserDetail.getShopId(),
        customUserDetail.getUserId());
  }
}
