package coffee.api.controllers.forecast;

import coffee.api.constants.Authority;
import coffee.api.dto.request.forecast.SearchForecastTrendsRequest;
import coffee.api.dto.response.forecast.GetForecastTrendsResponse;
import coffee.api.security.CustomUserDetail;
import coffee.api.services.services_interface.forecast.IGetForecastTrendsService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class GetForecastTrendsController {

  private final IGetForecastTrendsService getForecastTrendsService;

  @PostMapping("forecasts/trends")
  @PreAuthorize(Authority.OWNER_OR_MANAGER)
  public GetForecastTrendsResponse getForecastTrends(
      @AuthenticationPrincipal CustomUserDetail customUserDetail,
      @RequestBody @Valid SearchForecastTrendsRequest request) {
    return getForecastTrendsService.process(
        request,
        customUserDetail.getRoleName(),
        customUserDetail.getShopId(),
        customUserDetail.getUserId());
  }
}
