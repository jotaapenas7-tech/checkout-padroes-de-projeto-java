package br.com.dio.checkout.config;

import br.com.dio.checkout.util.Dinheiro;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConfiguracaoLojaTest {

    @Test
    @DisplayName("Singleton: sempre devolve a mesma instância")
    void sempreDevolveAMesmaInstancia() {
        assertSame(ConfiguracaoLoja.getInstancia(), ConfiguracaoLoja.getInstancia());
    }

    @Test
    @DisplayName("Singleton: a mesma instância é vista por várias threads ao mesmo tempo")
    void mesmaInstanciaEmVariasThreads() throws InterruptedException {
        Set<ConfiguracaoLoja> instancias = ConcurrentHashMap.newKeySet();
        ExecutorService executor = Executors.newFixedThreadPool(8);
        for (int i = 0; i < 100; i++) {
            executor.execute(() -> instancias.add(ConfiguracaoLoja.getInstancia()));
        }
        executor.shutdown();
        assertTrue(executor.awaitTermination(5, TimeUnit.SECONDS));

        assertEquals(1, instancias.size());
    }

    @Test
    @DisplayName("Expõe as regras gerais da loja")
    void expoeAsRegrasDaLoja() {
        ConfiguracaoLoja configuracao = ConfiguracaoLoja.getInstancia();

        assertEquals("DIO Store", configuracao.nomeLoja());
        assertEquals("SP", configuracao.ufOrigem());
        assertEquals(Dinheiro.de("199.90"), configuracao.valorMinimoFreteGratis());
    }
}
