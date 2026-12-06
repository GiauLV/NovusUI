package dev.novus.ui.core.command;

import dev.novus.ui.api.event.CloseReason;
import dev.novus.ui.core.NovusUIRuntime;
import dev.novus.ui.core.editor.InGameSetupEditor;
import dev.novus.ui.core.session.ManagedUiSession;
import dev.novus.ui.document.UiDocument;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Unified command dispatcher for {@code /novusui} and {@code /novusgui}.
 */
public final class NovusCommandDispatcher implements CommandExecutor, TabCompleter {

    private static final List<String> ROOT_SUBCOMMANDS = List.of(
            "open", "close", "list", "setup", "edit", "import", "iazip", "pack", "doctor", "debug", "reload"
    );

    private final NovusUIRuntime runtime;
    private final InGameSetupEditor setupEditor;
    private final PackOperations packOperations;
    private final Runnable reloadCallback;

    public interface PackOperations {
        String importScan(String project);

        String stageItemsAdder(String project);

        String packBuild(String project);

        String packRollback(String transactionId);

        String doctorReport();
    }

    public NovusCommandDispatcher(
            NovusUIRuntime runtime,
            InGameSetupEditor setupEditor,
            PackOperations packOperations,
            Runnable reloadCallback
    ) {
        this.runtime = Objects.requireNonNull(runtime, "runtime");
        this.setupEditor = Objects.requireNonNull(setupEditor, "setupEditor");
        this.packOperations = Objects.requireNonNull(packOperations, "packOperations");
        this.reloadCallback = Objects.requireNonNull(reloadCallback, "reloadCallback");
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            sendHelp(sender, label);
            return true;
        }
        String sub = args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "open" -> handleOpen(sender, args);
            case "close" -> handleClose(sender, args);
            case "list" -> handleList(sender);
            case "setup" -> handleSetup(sender, args);
            case "edit" -> handleEdit(sender, args);
            case "import" -> handleImport(sender, args);
            case "iazip" -> handleIazip(sender, args);
            case "pack" -> handlePack(sender, args);
            case "doctor" -> handleDoctor(sender);
            case "debug" -> handleDebug(sender, args);
            case "reload" -> handleReload(sender);
            default -> sendHelp(sender, label);
        }
        return true;
    }

    private void handleOpen(CommandSender sender, String[] args) {
        if (!sender.hasPermission("novusui.use")) {
            sender.sendMessage(Component.text("Missing permission: novusui.use", NamedTextColor.RED));
            return;
        }
        if (args.length < 2) {
            sender.sendMessage(Component.text("Usage: /novusui open <pageId> [player]", NamedTextColor.YELLOW));
            return;
        }
        Player target = args.length >= 3 ? Bukkit.getPlayerExact(args[2]) : (sender instanceof Player p ? p : null);
        if (target == null) {
            sender.sendMessage(Component.text("Target player must be online.", NamedTextColor.RED));
            return;
        }
        try {
            runtime.open(target, args[1]);
            sender.sendMessage(Component.text("Opened '" + args[1] + "' for " + target.getName() + ".", NamedTextColor.GREEN));
        } catch (IllegalArgumentException ex) {
            sender.sendMessage(Component.text(ex.getMessage(), NamedTextColor.RED));
        }
    }

    private void handleClose(CommandSender sender, String[] args) {
        Player target = args.length >= 2 ? Bukkit.getPlayerExact(args[1]) : (sender instanceof Player p ? p : null);
        if (target == null) {
            sender.sendMessage(Component.text("Target player must be online.", NamedTextColor.RED));
            return;
        }
        runtime.close(target.getUniqueId(), CloseReason.USER_REQUEST);
        sender.sendMessage(Component.text("Closed NovusUI session for " + target.getName() + ".", NamedTextColor.GREEN));
    }

    private void handleList(CommandSender sender) {
        String docs = runtime.getDocuments().stream()
                .map(UiDocument::id)
                .filter(id -> !id.startsWith("__setup_editor_"))
                .sorted()
                .collect(Collectors.joining(", "));
        sender.sendMessage(Component.text("Registered UI documents: " + (docs.isEmpty() ? "(none)" : docs), NamedTextColor.AQUA));
    }

    private void handleSetup(CommandSender sender, String[] args) {
        if (!sender.hasPermission("novusui.setup")) {
            sender.sendMessage(Component.text("Missing permission: novusui.setup", NamedTextColor.RED));
            return;
        }
        if (!(sender instanceof Player player)) {
            sender.sendMessage(Component.text("Only players can open the in-game visual setup editor.", NamedTextColor.RED));
            return;
        }
        String docId = args.length >= 2 ? args[1] : "welcome";
        setupEditor.openSetup(player.getUniqueId(), docId);
        sender.sendMessage(Component.text("Opened In-Game Visual Setup Editor for '" + docId + "'.", NamedTextColor.GREEN));
    }

    private void handleEdit(CommandSender sender, String[] args) {
        if (!sender.hasPermission("novusui.setup")) {
            sender.sendMessage(Component.text("Missing permission: novusui.setup", NamedTextColor.RED));
            return;
        }
        if (!(sender instanceof Player player)) {
            sender.sendMessage(Component.text("Only players can open the in-game visual setup editor.", NamedTextColor.RED));
            return;
        }
        if (args.length < 2) {
            sender.sendMessage(Component.text("Usage: /novusui edit <id>", NamedTextColor.YELLOW));
            return;
        }
        setupEditor.openSetup(player.getUniqueId(), args[1]);
        sender.sendMessage(Component.text("Editing '" + args[1] + "' in In-Game Visual Setup Editor.", NamedTextColor.GREEN));
    }

    private void handleImport(CommandSender sender, String[] args) {
        if (!sender.hasPermission("novusui.import")) {
            sender.sendMessage(Component.text("Missing permission: novusui.import", NamedTextColor.RED));
            return;
        }
        if (args.length < 3 || !"scan".equalsIgnoreCase(args[1])) {
            sender.sendMessage(Component.text("Usage: /novusui import scan <project>", NamedTextColor.YELLOW));
            return;
        }
        sender.sendMessage(Component.text(packOperations.importScan(args[2]), NamedTextColor.AQUA));
    }

    private void handleIazip(CommandSender sender, String[] args) {
        if (!sender.hasPermission("novusui.pack.stage")) {
            sender.sendMessage(Component.text("Missing permission: novusui.pack.stage", NamedTextColor.RED));
            return;
        }
        String project = args.length >= 2 ? args[1] : "default";
        sender.sendMessage(Component.text(packOperations.stageItemsAdder(project), NamedTextColor.GREEN));
    }

    private void handlePack(CommandSender sender, String[] args) {
        if (!sender.hasPermission("novusui.pack.stage")) {
            sender.sendMessage(Component.text("Missing permission: novusui.pack.stage", NamedTextColor.RED));
            return;
        }
        if (args.length < 2) {
            sender.sendMessage(Component.text("Usage: /novusui pack <build|rollback> [arg]", NamedTextColor.YELLOW));
            return;
        }
        String action = args[1].toLowerCase(Locale.ROOT);
        switch (action) {
            case "build" -> {
                String project = args.length >= 3 ? args[2] : "default";
                sender.sendMessage(Component.text(packOperations.packBuild(project), NamedTextColor.GREEN));
            }
            case "rollback" -> {
                if (args.length < 3) {
                    sender.sendMessage(Component.text("Usage: /novusui pack rollback <transactionId>", NamedTextColor.YELLOW));
                    return;
                }
                sender.sendMessage(Component.text(packOperations.packRollback(args[2]), NamedTextColor.YELLOW));
            }
            default -> sender.sendMessage(Component.text("Usage: /novusui pack <build|rollback> [arg]", NamedTextColor.YELLOW));
        }
    }

    private void handleDoctor(CommandSender sender) {
        if (!sender.hasPermission("novusui.debug")) {
            sender.sendMessage(Component.text("Missing permission: novusui.debug", NamedTextColor.RED));
            return;
        }
        sender.sendMessage(Component.text(packOperations.doctorReport(), NamedTextColor.AQUA));
    }

    private void handleDebug(CommandSender sender, String[] args) {
        if (!sender.hasPermission("novusui.debug")) {
            sender.sendMessage(Component.text("Missing permission: novusui.debug", NamedTextColor.RED));
            return;
        }
        if (args.length < 2) {
            sender.sendMessage(Component.text("Usage: /novusui debug <stats|session|trace>", NamedTextColor.YELLOW));
            return;
        }
        var mgr = runtime.getSessionManager();
        switch (args[1].toLowerCase(Locale.ROOT)) {
            case "stats" -> sender.sendMessage(Component.text(
                    "NovusUI Stats | renderer=" + runtime.getRendererName()
                            + " | active=" + mgr.activeSessions().size()
                            + " | totalOpened=" + mgr.getTotalOpened()
                            + " | totalClosed=" + mgr.getTotalClosed(),
                    NamedTextColor.AQUA));
            case "session" -> {
                if (!(sender instanceof Player p)) {
                    sender.sendMessage(Component.text("Active sessions: " + mgr.activeSessions().size(), NamedTextColor.AQUA));
                    return;
                }
                ManagedUiSession s = mgr.getSession(p.getUniqueId()).orElse(null);
                if (s == null) {
                    sender.sendMessage(Component.text("No active NovusUI session.", NamedTextColor.GRAY));
                } else {
                    sender.sendMessage(Component.text(
                            "Session " + s.getSessionId() + " | state=" + s.getState()
                                    + " | doc=" + s.getDocument().id()
                                    + " | page=" + s.getActivePageId(),
                            NamedTextColor.AQUA));
                }
            }
            case "trace" -> sender.sendMessage(Component.text(
                    "Trace snapshot: activeSessions=" + mgr.activeSessions().size()
                            + ", registeredDocs=" + runtime.getDocuments().size(),
                    NamedTextColor.AQUA));
            default -> sender.sendMessage(Component.text("Usage: /novusui debug <stats|session|trace>", NamedTextColor.YELLOW));
        }
    }

    private void handleReload(CommandSender sender) {
        if (!sender.hasPermission("novusui.admin")) {
            sender.sendMessage(Component.text("Missing permission: novusui.admin", NamedTextColor.RED));
            return;
        }
        reloadCallback.run();
        sender.sendMessage(Component.text("NovusUI configuration and pages reloaded.", NamedTextColor.GREEN));
    }

    private static void sendHelp(CommandSender sender, String label) {
        sender.sendMessage(Component.text(
                "/" + label + " <open|close|list|setup|edit|import|iazip|pack|doctor|debug|reload>",
                NamedTextColor.GOLD));
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            String prefix = args[0].toLowerCase(Locale.ROOT);
            return ROOT_SUBCOMMANDS.stream()
                    .filter(s -> s.startsWith(prefix))
                    .toList();
        }
        if (args.length == 2) {
            String sub = args[0].toLowerCase(Locale.ROOT);
            if ("open".equals(sub) || "edit".equals(sub) || "setup".equals(sub)) {
                List<String> ids = new ArrayList<>();
                for (UiDocument doc : runtime.getDocuments()) {
                    if (!doc.id().startsWith("__setup_editor_")) {
                        ids.add(doc.id());
                    }
                }
                return ids;
            }
            if ("import".equals(sub)) {
                return List.of("scan");
            }
            if ("pack".equals(sub)) {
                return List.of("build", "rollback");
            }
            if ("debug".equals(sub)) {
                return List.of("stats", "session", "trace");
            }
        }
        return List.of();
    }
}
