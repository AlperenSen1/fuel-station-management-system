package station.app;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.layout.BorderPane;
import javafx.stage.Stage;
import station.common.Db;
import station.live.LiveView;
import station.plate.PlateView;
import station.price.PriceView;
import station.report.ReportView;
import station.shop.ShopView;
import station.tank.TankView;
import station.tank.TankWarningBar;

public class MainApp extends Application {
    @Override
    public void start(Stage stage) throws Exception {
        Db.init();
        TabPane tabs = new TabPane(
                new Tab("Pompalar", new LiveView()),
                new Tab("Fiyatlar", new PriceView()),
                new Tab("Market", new ShopView()),
                new Tab("Plaka", new PlateView()),
                new Tab("Tanklar", new TankView()),
                new Tab("Rapor", new ReportView()));
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        BorderPane root = new BorderPane(tabs);
        root.setTop(new TankWarningBar());
        stage.setTitle("Akaryakıt İstasyonu");
        stage.setScene(new Scene(root, 1000, 650));
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
