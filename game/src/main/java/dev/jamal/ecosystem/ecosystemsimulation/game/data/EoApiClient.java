package dev.jamal.ecosystem.ecosystemsimulation.game.data;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpClient.Redirect;
import java.net.http.HttpClient.Version;
import java.net.http.HttpResponse.BodyHandlers;
import java.time.Duration;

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

    this.request = HttpRequest.newBuilder().uri(URI.create("https://eonet.gsfc.nasa.gov/api/v2.1/events"))
        .build();

    this.resp = http.send(request, BodyHandlers.ofString());
    System.out.println(resp.body());
  }

  @Override
  public String toString() {

    return "Request: " + this.request + " ,Response: " + this.resp;
  }

}
