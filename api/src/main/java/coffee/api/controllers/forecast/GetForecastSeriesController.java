package coffee.api.controllers.forecast;

import coffee.api.constants.Authority;
import coffee.api.dto.request.forecast.SearchForecastSeriesRequest;
import coffee.api.dto.response.forecast.GetForecastSeriesResponse;
import coffee.api.security.CustomUserDetail;
import coffee.api.services.services_interface.forecast.IGetForecastSeriesService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class GetForecastSeriesController {

  private final IGetForecastSeriesService getForecastSeriesService;

  @PostMapping("forecasts/series")
  @PreAuthorize(Authority.OWNER_OR_MANAGER)
  public GetForecastSeriesResponse getForecastSeries(
      @AuthenticationPrincipal CustomUserDetail customUserDetail,
      @RequestBody @Valid SearchForecastSeriesRequest request) {
    return getForecastSeriesService.process(
        request,
        customUserDetail.getRoleName(),
        customUserDetail.getShopId(),
        customUserDetail.getUserId());
  }
}
