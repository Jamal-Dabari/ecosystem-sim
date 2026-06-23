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

    private final HttpClient http;
    private final HttpRequest request;
    private final HttpResponse<String> resp;

    private final String EVENTS_URL = "https://eonet.gsfc.nasa.gov/api/v3/events";
    private final String CATEGORIES_URL = "https://eonet.gsfc.nasa.gov/api/v3/categories";
    private final String SOURCES_URL = "";

    public EoApiClient() throws IOException, InterruptedException {
        this.http = HttpClient.newBuilder()
                .version(Version.HTTP_2)
                .followRedirects(Redirect.NORMAL)
                .connectTimeout(Duration.ofSeconds(20))
                .build();

        this.request = HttpRequest.newBuilder().uri(URI.create("https://eonet.gsfc.nasa.gov/api/v2.1/events?status=open"))
                .build();

        this.resp = http.send(request, BodyHandlers.ofString());
        System.out.println(resp.body());
    }

    public void fetch() {
        HttpRequest request = new HttpRequest() {
            @Override
            public Optional<BodyPublisher> bodyPublisher() {
                return Optional.empty();
            }

            @Override
            public String method() {
                return "";
            }

            @Override
            public Optional<Duration> timeout() {
                return Optional.empty();
            }

            @Override
            public boolean expectContinue() {
                return false;
            }

            @Override
            public URI uri() {
                return null;
            }

            @Override
            public Optional<Version> version() {
                return Optional.empty();
            }

            @Override
            public HttpHeaders headers() {
                return null;
            }
        };
    }

    public List<EoEvent> parseEvents(){

        return null;
    }

    @Override
    public String toString() {

        return "Request: " + this.request + " ,Response: " + this.resp;
    }

}
