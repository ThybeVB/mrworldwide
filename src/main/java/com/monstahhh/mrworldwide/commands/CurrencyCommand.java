package com.monstahhh.mrworldwide.commands;

import com.monstahhh.http.HttpClient;
import com.monstahhh.http.HttpMethod;
import com.monstahhh.http.HttpResponse;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import net.dv8tion.jda.api.interactions.InteractionHook;
import org.jetbrains.annotations.NotNull;
import org.json.JSONObject;

import java.awt.*;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class CurrencyCommand extends ListenerAdapter {

    private static final long RATES_TTL_MILLIS = 60 * 60 * 1000L;

    private static final Map<String, CachedRates> ratesCache = new ConcurrentHashMap<>();

    @Override
    public void onSlashCommandInteraction(@NotNull SlashCommandInteractionEvent event) {
        if (event.getGuild() == null || !event.getName().equals("convert"))
            return;

        event.deferReply(false).queue();
        InteractionHook hook = event.getHook();

        try {
            double amount = event.getOption("amount").getAsDouble();
            String currentCurrency = event.getOption("originalcurrency").getAsString();
            String destinationCurrency = event.getOption("newcurrency").getAsString();

            if (currentCurrency.equalsIgnoreCase(destinationCurrency)) {
                EmbedBuilder eb = errorEmbed("Converter Error", "You can't enter the same currency twice!");
                hook.sendMessageEmbeds(eb.build()).setEphemeral(false).queue();
                return;
            }

            float[] prices = getValueFor(currentCurrency, destinationCurrency, amount);
            if (prices != null) {
                if (prices[0] == 503 && prices[1] == 0) {
                    EmbedBuilder eb = errorEmbed("Server Error", "503: Currency Server was unable to be reached.");
                    hook.sendMessageEmbeds(eb.build()).setEphemeral(false).queue();
                } else {
                    MessageEmbed embed = getCurrencyEmbed(prices[0], prices[1], currentCurrency, destinationCurrency);
                    hook.sendMessageEmbeds(embed).setEphemeral(false).queue();
                }
            } else {
                EmbedBuilder eb = errorEmbed("Currency Error", "It seems that one or both of the currencies are wrong or don't exist.");
                hook.sendMessageEmbeds(eb.build()).setEphemeral(false).queue();
            }


        } catch (Exception e) {
            EmbedBuilder eb = errorEmbed("Currency Error", "It seems that one or both of the currencies are wrong or don't exist.");
            hook.sendMessageEmbeds(eb.build()).setEphemeral(false).queue();
        }
    }

    private EmbedBuilder errorEmbed(String field, String message) {
        return new EmbedBuilder()
                .setTitle("Mr. Error")
                .setColor(Color.RED)
                .addField(field, message, false);
    }

    private float[] getValueFor(String base, String destination, double amount) {
        try {
            String baseCode = base.toUpperCase();
            JSONObject rates = getRatesFor(baseCode);
            if (rates == null)
                return null;

            String destinationCode = destination.toUpperCase();
            if (!rates.has(destinationCode))
                return null;

            float rate = (float) rates.getDouble(destinationCode);
            float newPrice = rate * (float) amount;

            return new float[]{(float) amount, newPrice};

        } catch (Exception e) {
            String message = e.getMessage();
            if (message != null && message.contains("503")) {
                return new float[]{503, 0};
            }
            System.out.println("Currency#getValueFor Error:" + message);
            return null;
        }
    }

    private JSONObject getRatesFor(String baseCode) throws Exception {
        CachedRates cached = ratesCache.get(baseCode);
        if (cached != null && (System.currentTimeMillis() - cached.fetchedAt) < RATES_TTL_MILLIS)
            return cached.rates;

        String url = "https://open.er-api.com/v6/latest/" + baseCode;
        HttpResponse result = new HttpClient().request(HttpMethod.GET, url);
        String res = result.asString();

        JSONObject obj = new JSONObject(res);
        if (!"success".equals(obj.optString("result")) || !obj.has("rates"))
            return null;

        JSONObject rates = obj.getJSONObject("rates");
        ratesCache.put(baseCode, new CachedRates(rates, System.currentTimeMillis()));

        return rates;
    }

    private static final class CachedRates {
        private final JSONObject rates;
        private final long fetchedAt;

        private CachedRates(JSONObject rates, long fetchedAt) {
            this.rates = rates;
            this.fetchedAt = fetchedAt;
        }
    }

    private MessageEmbed getCurrencyEmbed(float old, float newPrice, String origin, String destination) {
        String title = origin.toUpperCase() + " -> " + destination.toUpperCase();
        String priceStr = String.format("%.2f", newPrice);
        String finalStr = old + " " + origin.toUpperCase() + " -> " + priceStr + " " + destination.toUpperCase();

        EmbedBuilder eb = new EmbedBuilder();
        eb.setColor(Color.GREEN);
        eb.setTitle("Currency Converter");
        eb.addField(title, finalStr, true);

        return eb.build();
    }
}
