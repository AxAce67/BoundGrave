package sh.aki.boundgrave.grave;

import net.milkbowl.vault.economy.Economy;
import net.milkbowl.vault.economy.EconomyResponse;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.RegisteredServiceProvider;

/** Money through Vault. Only loaded once a Vault plugin is known to be present. */
final class Money {

    private final Economy economy;

    private Money(Economy economy) {
        this.economy = economy;
    }

    /** Null when there is no Vault or no economy plugin. Asked each time, as they can come later than this plugin. */
    static Money find() {
        RegisteredServiceProvider<Economy> rsp = Bukkit.getServicesManager().getRegistration(Economy.class);
        return rsp == null ? null : new Money(rsp.getProvider());
    }

    double balance(Player player) {
        return economy.getBalance(player);
    }

    boolean take(Player player, double amount) {
        if (!economy.has(player, amount)) {
            return false;
        }
        EconomyResponse r = economy.withdrawPlayer(player, amount);
        return r != null && r.transactionSuccess();
    }

    boolean give(Player player, double amount) {
        EconomyResponse r = economy.depositPlayer(player, amount);
        return r != null && r.transactionSuccess();
    }

    String format(double amount) {
        return economy.format(amount);
    }
}
