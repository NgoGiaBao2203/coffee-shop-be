-- =========================================
-- Table: forecast_runs (one row per AI forecast run)
-- =========================================
CREATE TABLE forecast_runs (
    forecast_run_id UUID PRIMARY KEY NOT NULL,
    status INTEGER NOT NULL DEFAULT 0, -- 0 = running, 1 = success, 2 = failed
    as_of DATE NOT NULL,
    horizon_months INTEGER NOT NULL,
    trend_count INTEGER NOT NULL DEFAULT 0, -- number of item_trends rows of the run
    error_message VARCHAR(500),
    started_at TIMESTAMP NOT NULL DEFAULT (now() AT TIME ZONE 'Asia/Ho_Chi_Minh'),
    finished_at TIMESTAMP
);

-- =========================================
-- Table: item_trends (one row per forecasted item)
-- shop_id NULL = whole chain (drink_id is also NULL, drinks are per shop)
-- =========================================
CREATE TABLE item_trends (
    item_trend_id UUID PRIMARY KEY NOT NULL,
    forecast_run_id UUID NOT NULL,
    shop_id UUID,
    drink_id UUID,
    drink_key VARCHAR(100) NOT NULL, -- normalized drink name, same drink across shops
    drink_name VARCHAR(100) NOT NULL,
    trend VARCHAR(20) NOT NULL,
    change_pct DECIMAL(10, 2),
    model VARCHAR(20) NOT NULL,
    backtest_wape DECIMAL(10, 4)
);

ALTER TABLE item_trends
ADD CONSTRAINT fk_item_trends_forecast_run FOREIGN KEY (forecast_run_id) REFERENCES forecast_runs (forecast_run_id) ON DELETE CASCADE;

ALTER TABLE item_trends
ADD CONSTRAINT fk_item_trends_shop FOREIGN KEY (shop_id) REFERENCES shops (shop_id);

ALTER TABLE item_trends
ADD CONSTRAINT fk_item_trends_drink FOREIGN KEY (drink_id) REFERENCES drinks (drink_id);

-- =========================================
-- Table: monthly_revenues (monthly revenue, actual and forecast)
-- shop_id NULL = whole chain
-- =========================================
CREATE TABLE monthly_revenues (
    monthly_revenue_id UUID PRIMARY KEY NOT NULL,
    forecast_run_id UUID NOT NULL,
    shop_id UUID,
    drink_key VARCHAR(100) NOT NULL,
    month_start DATE NOT NULL, -- first day of the month
    value_type INTEGER NOT NULL, -- 0 = actual, 1 = forecast
    revenue DECIMAL(18, 2) NOT NULL,
    is_partial BOOLEAN NOT NULL DEFAULT false
);

ALTER TABLE monthly_revenues
ADD CONSTRAINT fk_monthly_revenues_forecast_run FOREIGN KEY (forecast_run_id) REFERENCES forecast_runs (forecast_run_id) ON DELETE CASCADE;

ALTER TABLE monthly_revenues
ADD CONSTRAINT fk_monthly_revenues_shop FOREIGN KEY (shop_id) REFERENCES shops (shop_id);
