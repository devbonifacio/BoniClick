package dev.bonifacio.autoclicker;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Guarda as configurações do auto clicker no celular (SharedPreferences).
 * A tela (MainActivity) salva aqui, e o serviço (ClickService) lê daqui
 * na hora de começar a clicar. Assim os dois "conversam" sem complicação.
 */
final class Config {

    long interval = 1000; // pausa entre um clique e outro (ms)
    long press = 50;      // quanto tempo o dedo fica "apertando" (ms)
    int repeat = 0;       // quantos cliques fazer (0 = infinito)
    long random = 0;      // variação aleatória somada na pausa (ms)

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("config", Context.MODE_PRIVATE);
    }

    static Config load(Context c) {
        SharedPreferences p = prefs(c);
        Config k = new Config();
        k.interval = p.getLong("interval", 1000);
        k.press = p.getLong("press", 50);
        k.repeat = p.getInt("repeat", 0);
        k.random = p.getLong("random", 0);
        return k;
    }

    void save(Context c) {
        prefs(c).edit()
                .putLong("interval", interval)
                .putLong("press", press)
                .putInt("repeat", repeat)
                .putLong("random", random)
                .apply();
    }
}
