package coffee.api.controllers.forecast;

import coffee.api.constants.Authority;
import coffee.api.dto.response.forecast.CreateForecastRunResponse;
import coffee.api.dto.result.AiForecastRunResult;
import coffee.api.enums.ResponseCode;
import coffee.api.security.CustomUserDetail;
import coffee.api.services.services_interface.forecast.ICreateForecastRunService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class CreateForecastRunController {

  private final ICreateForecastRunService createForecastRunService;

  @PostMapping("forecast-run/create")
  @PreAuthorize(Authority.OWNER)
  public ResponseEntity<CreateForecastRunResponse> createForecastRun(
      @AuthenticationPrincipal CustomUserDetail customUserDetail) {
    AiForecastRunResult run = createForecastRunService.process(customUserDetail.getRoleName());
    return ResponseEntity.ok()
        .body(CreateForecastRunResponse.of(ResponseCode.SUCCESS, "Forecast run started", run));
  }
}
