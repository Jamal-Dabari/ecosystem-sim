package dev.jamal.ecosystem.ecosystemsimulation.game.data;

import com.google.gson.JsonArray;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpClient.Redirect;
import java.net.http.HttpClient.Version;
import java.net.http.HttpHeaders;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.time.Duration;
import java.util.List;
import java.util.Optional;

public class EoApiClient {

    private static EoApiClient eoApiClient = null;
    private static HttpClient httpClient;

    private final String EVENTS_URL = "https://eonet.gsfc.nasa.gov/api/v3/events?limit=5&status=open";
    private final String CATEGORIES_URL = "https://eonet.gsfc.nasa.gov/api/v3/categories?";

    // TODO: Find Sources Url
    //  private final String SOURCES_URL = "";

    private EoApiClient() throws IOException, InterruptedException {

        httpClient = HttpClient.newBuilder()
                .version(Version.HTTP_2)
                .followRedirects(Redirect.NORMAL)
                .connectTimeout(Duration.ofSeconds(20))
                .build();

    }

    public static synchronized EoApiClient getInstance() throws IOException, InterruptedException {
        if (eoApiClient == null){
            eoApiClient = new EoApiClient();
        }
        return eoApiClient;
    }

    // Public API Methods
    public String getEvents() throws IOException, InterruptedException {
        return get(EVENTS_URL);
    }

    public String getCategories() throws IOException, InterruptedException {
        return get(CATEGORIES_URL);
    }



    // Internals
    private static HttpRequest buildGetRequest(String url){
        return HttpRequest.newBuilder()
                .uri(URI.create(url))
                .header("Accept", "application/json")
                .timeout(Duration.ofSeconds(30))
                .GET()
                .build();

    }

    private static String get(String path) throws IOException, InterruptedException {
        HttpRequest request = buildGetRequest(path);
        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        return handleResponse(response);
    }

    // TODO: Fill in the rest of the response codes
    private static String handleResponse(HttpResponse<String> response) throws IOException, InterruptedException {
        int status = response.statusCode();

        if (status >= 200 && status < 300){
            return response.body();
        } else if (status == 429){
            throw new IOException("Rate Limit Hit");
        }
        else {
            throw new IOException("Unexpected Status " + status + " :" + response.body());
        }


    }


}
