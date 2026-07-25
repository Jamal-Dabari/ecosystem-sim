package dev.jamal.ecosystem.ecosystemsimulation.game.services;

import com.google.gson.Gson;
import dev.jamal.ecosystem.ecosystemsimulation.game.data.EoApiClient;
import dev.jamal.ecosystem.ecosystemsimulation.game.data.EoCategory;
import dev.jamal.ecosystem.ecosystemsimulation.game.data.EoEvent;
import dev.jamal.ecosystem.ecosystemsimulation.game.data.EoResponse;

import java.io.IOException;

public class EoApiService {

    private static final Gson gson = new Gson();
    private final EoApiClient client;

    public EoApiService() throws IOException, InterruptedException {
        this.client = EoApiClient.getInstance();
    }

    public EoResponse decodeEvents() throws IOException, InterruptedException {
        String json = client.getEvents();
        EoResponse response = gson.fromJson(json, EoResponse.class);
        for (EoEvent e : response.getEvents()){
            System.out.println(e.getTitle() + "\n" + e.getId());
        }
        return gson.fromJson(json, EoResponse.class);
    }

    public EoResponse decodeCategories() throws IOException, InterruptedException {
        String json = client.getCategories();
        EoResponse response = gson.fromJson(json, EoResponse.class);
        for (EoCategory e : response.getCategories()){
            System.out.println(e.getTitle());
        }

        return gson.fromJson(json, EoResponse.class);
    }



}
