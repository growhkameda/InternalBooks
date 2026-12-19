# GrowLibrary（InternalBooks）DBのイメージ
# MySQL 8.4 に、文字コードの設定と初期データ（init-sql）を入れたもの。
# 初期データが流れるのは、データ領域が空の初回起動のときだけ。
# ユーザー・パスワードは compose の環境変数で渡す（イメージには入れない）。
FROM mysql:8.4

COPY conf.d/ /etc/mysql/conf.d/
COPY init-sql/ /docker-entrypoint-initdb.d/
