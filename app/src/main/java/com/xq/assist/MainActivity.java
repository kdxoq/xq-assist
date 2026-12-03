    private void buildUi() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(80, 60, 80, 60);
        root.setGravity(Gravity.START);

        TextView title = new TextView(this);
        title.setText("XQ Assist");
        title.setTextSize(30);
        root.addView(title);

        status = new TextView(this);
        status.setTextSize(17);
        status.setText("检查 root 中…");
        status.setPadding(0, 20, 0, 40);
        root.addView(status);

        TextView tip = new TextView(this);
        tip.setTextSize(15);
        tip.setText("目标: " + Config.GAME_PKG
                + "\n\n1) 先点「标定棋盘」，在棋盘上点左上、右上、右下、左下四个交叉点\n"
                + "2) 点「启动辅助」\n"
                + "3) 切换到象棋 App，绿色箭头为建议着法");
        tip.setPadding(0, 0, 0, 40);
        root.addView(tip);

        Button bCalib = new Button(this);
        bCalib.setText("标定棋盘");
        bCalib.setTextSize(18);
        bCalib.setOnClickListener(new android.view.View.OnClickListener() {
            @Override
            public void onClick(android.view.View v) {
                startActivity(new Intent(MainActivity.this, CalibrationActivity.class));
            }
        });
        root.addView(bCalib);

        Button bStart = new Button(this);
        bStart.setText("启动辅助");
        bStart.setTextSize(18);
        bStart.setOnClickListener(new android.view.View.OnClickListener() {
            @Override
            public void onClick(android.view.View v) {
                if (!RootShell.init()) {
                    Toast.makeText(MainActivity.this,
                            "未获取 root，先允许 su 授权", Toast.LENGTH_LONG).show();
                    return;
                }
                Intent i = new Intent(MainActivity.this, AssistService.class);
                if (Build.VERSION.SDK_INT >= 26) startForegroundService(i);
                else startService(i);
                Toast.makeText(MainActivity.this,
                        "已启动，请切到象棋 App", Toast.LENGTH_SHORT).show();
            }
        });
        root.addView(bStart);

        Button bStop = new Button(this);
        bStop.setText("停止辅助");
        bStop.setTextSize(18);
        bStop.setOnClickListener(new android.view.View.OnClickListener() {
            @Override
            public void onClick(android.view.View v) {
                stopService(new Intent(MainActivity.this, AssistService.class));
                Toast.makeText(MainActivity.this, "已停止", Toast.LENGTH_SHORT).show();
            }
        });
        root.addView(bStop);

        setContentView(root, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));
    }
