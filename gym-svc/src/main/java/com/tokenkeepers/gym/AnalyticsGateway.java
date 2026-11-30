package com.tokenkeepers.gym;

import com.tokenkeepers.gym.client.analytics.TrainingLogsApi;                     // GENERATED client interface
import com.tokenkeepers.gym.client.analytics.model.ErrorResponseDto;             // GENERATED client model
import com.tokenkeepers.gym.client.analytics.model.LogTrainingRequestDto;        // GENERATED client model
import com.tokenkeepers.gym.client.analytics.model.TrainerMonthlySummaryDto;     // GENERATED client model
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientResponseException;

/**
 * Calls analytics-svc and translates its failures into gym-svc's own errors:
 *   analytics 400              -> gym 400
 *   analytics 503 / not reachable / timeout -> gym 503
 *   anything else              -> gym 500
 */
@Component
public class AnalyticsGateway {

    private final TrainingLogsApi trainingLogsApi;

    public AnalyticsGateway(TrainingLogsApi trainingLogsApi) {
        this.trainingLogsApi = trainingLogsApi;
    }

    public TrainerMonthlySummaryDto logTraining(LogTrainingRequestDto request) {
        try {
            return trainingLogsApi.logTraining(request).getBody();   // <- the HTTP call
        } catch (HttpClientErrorException.BadRequest e) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "ANALYTICS_REJECTED", errorMessage(e));
        } catch (HttpServerErrorException.ServiceUnavailable e) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "ANALYTICS_UNAVAILABLE", errorMessage(e));
        } catch (ResourceAccessException e) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "ANALYTICS_UNAVAILABLE",
                    "analytics-svc is not reachable: " + e.getMessage());
        } catch (RestClientResponseException e) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "ANALYTICS_ERROR",
                    "analytics-svc returned " + e.getStatusCode().value());
        }
    }

    /** analytics-svc errors follow the shared ErrorResponse schema, so we can read them as a typed object. */
    private static String errorMessage(RestClientResponseException e) {
        try {
            ErrorResponseDto error = e.getResponseBodyAs(ErrorResponseDto.class);
            if (error != null) {
                return "analytics-svc: " + error.getMessage();
            }
        } catch (RuntimeException ignored) {
            // body was not an ErrorResponse; fall through
        }
        return "analytics-svc: " + e.getResponseBodyAsString();
    }
}
