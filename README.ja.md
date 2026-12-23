<div align="center">

<img src=".github/icon.png" width="96" height="96" alt="">

# BoundGrave

死んだ場所にお墓を立て、アイテムと経験値を残します（Minecraft / Paper・Purpur 用）

[![build](https://img.shields.io/github/actions/workflow/status/AxAce67/BoundGrave/ci.yml?branch=main&label=build)](https://github.com/AxAce67/BoundGrave/actions/workflows/ci.yml) [![release](https://img.shields.io/github/v/release/AxAce67/BoundGrave?include_prereleases&label=release)](https://github.com/AxAce67/BoundGrave/releases) [![license](https://img.shields.io/github/license/AxAce67/BoundGrave)](LICENSE)<br>
![Minecraft](https://img.shields.io/badge/Minecraft-1.20.6%E2%80%9326.3-62B47A) ![server](https://img.shields.io/badge/server-Paper%20%7C%20Purpur-1E88E5) ![Java](https://img.shields.io/badge/Java-21%2B-E76F00)

[English](README.md) | **日本語**

</div>

ダウンロード: [CraftShelf](https://shelf.aki.sh/p/boundgrave) · [GitHub Releases](https://github.com/AxAce67/BoundGrave/releases)

プレイヤーが死ぬと、その場所に本人の頭のお墓が立ちます。アイテムと経験値はお墓に入り、地面に散らばりません。

<img src=".github/images/ja/grave.jpg" width="100%" alt="お墓。中身と残り時間が上に出ます">

## できること

- お墓を右クリックすると、アイテムと経験値がすべて戻ります。防具は空いていれば自動で装備され、持ちきれない分はお墓に残ります
- しゃがんで右クリックすると、取り出さずに中身を見られます。お墓を壊すと、中身がその場に落ちます
- 最初の 15 分は持ち主だけが開けられ、そのあとは誰でも開けられます。30 分で期限が切れ、中身が落ちます。どちらの時間も変えられます
- 爆発、ピストン、水や溶岩、モブでは壊れません。サーバーを再起動しても残ります
- 溶岩や水の中、奈落で死んだときは、近くの空いた場所に立ちます。WorldGuard などで本人が建築できない場所も、なるべく避けます
- 生き返ると、お墓の場所を指すコンパスを受け取ります。経験値レベルを払ってお墓へ飛ぶ `/graves tp` も使えます（初期設定はオフ）
- 管理者は、死んだときに持っていたものを見て、本人に返せます
- [BoundPack](https://github.com/AxAce67/BoundPack) を `on-death: drop` で使うと、バックパックの中身もお墓に入ります

## はじめ方

1. jar を `plugins/` に入れてサーバーを起動します。これだけで、誰かが死ぬとお墓が立ちます。
2. 時間などは `plugins/BoundGrave/config.yml` で変え、`/graves reload` で反映します。

keepInventory が有効なワールドでは、アイテムを落とさないので、お墓は立ちません。

## コマンドと権限

| コマンド | 権限 | 内容 |
|---|---|---|
| `/graves` | `boundgrave.use` | 自分のお墓の座標と残り時間 |
| `/graves compass [番号]` | `boundgrave.use` | お墓を指すコンパスを受け取る（番号を省くと一番新しいお墓） |
| `/graves tp [番号]` | `boundgrave.use` | 自分のお墓にテレポート（`teleport.enabled` のとき。レベルを消費） |
| `/graves tp <プレイヤー> [番号]` | `boundgrave.admin` | 他のプレイヤーのお墓にテレポート |
| `/graves list <プレイヤー>` | `boundgrave.admin` | 他のプレイヤーのお墓 |
| `/graves deaths <プレイヤー>` | `boundgrave.admin` | 最近死んだときの持ち物 |
| `/graves restore <プレイヤー> <番号>` | `boundgrave.admin` | その持ち物と経験値を戻す（相手がオンラインのとき） |
| `/graves reload` | `boundgrave.admin` | 設定とメッセージを再読み込み |

`boundgrave.use`（全員）があると、死んだときにお墓ができます。`boundgrave.admin`（OP）は、どのお墓でも開けたり壊したりできます。

## 設定

`plugins/BoundGrave/config.yml` にあります。ファイルの中に英語の説明も付いています。時間は `45s`、`30m`、`2h`、`1d`、`never` のように書きます。

| 項目 | 初期設定 | 内容 |
|---|---|---|
| `language` | `auto` | メッセージの言語。`auto` はプレイヤーのゲームの言語 |
| `grave.expire-after` | `30m` | お墓が残る時間 |
| `grave.on-expire` | `drop` | 期限が切れたとき、中身を落とす（`drop`）か消す（`delete`）か |
| `grave.public-after` | `15m` | 誰でも開けられるようになるまでの時間。`never` なら持ち主と管理者だけ |
| `grave.max-per-player` | `5` | 1 人のお墓の数。超えると古いものから期限が切れる。`0` で制限なし |
| `grave.xp` | `dropped` | お墓に入れる経験値。Minecraft が落とす分（`dropped`）、全部（`all`）、入れない（`none`） |
| `grave.search-radius` | `5` | 死んだ場所に置けないとき、空いた場所を探す範囲（ブロック） |
| `grave.death-message` | `true` | お墓の場所を本人に知らせる |
| `grave.keep-leftovers` | `true` | 持ちきれないアイテムをお墓に残す。`false` なら足元に落とす |
| `grave.disabled-worlds` | なし | お墓を立てないワールド |
| `grave.ignored-items` | なし | お墓に入れないアイテム。例: `[TOTEM_OF_UNDYING]` |
| `grave.respect-protection` | `true` | 本人が建築できない場所を避ける |
| `grave.block` | `PLAYER_HEAD` | お墓のブロック |
| `grave.hologram` | オン | お墓の上の文字。`{player}`、`{contents}`、`{items}`、`{xp}`、`{time}` が使える |
| `death-log.keep` | `10` | 1 人あたり何回分の死亡記録を残すか。`0` で記録しない |
| `compass.enabled`、`compass.on-respawn` | `true` | コンパスを使うか、生き返ったときに渡すか |
| `teleport.enabled` | `false` | `/graves tp` を全員が使えるようにする。管理者はいつでも使える |
| `teleport.cost-levels` | `5` | `/graves tp` で払うレベル |

メッセージを変えるには、`plugins/BoundGrave/lang/messages_ja.properties` を作り、変えたいものだけを書きます。

## アイテムを失わない仕組み

- お墓は、落ちるアイテムを取り出す前に `plugins/BoundGrave/graves/` へ保存します。保存できなければ、アイテムはいつもどおり地面に落ちます。
- 死んだ直後に、空になったインベントリを保存します。回収したときは、プレイヤーを保存してからお墓のファイルを消します。
  そのため、途中でサーバーが落ちても、アイテムが両方に残ったり、どちらからも消えたりしません。
- お墓を立てたあとにワールドが保存されていなくても、その場所が読み込まれたときに頭を置き直します。

コードを変えるたびに、本物のサーバーとボットで、お墓の作成、保護、回収、再起動、期限切れなどを試しています。

## 動作環境

- Paper 1.20.6〜26.3、または Purpur などの派生版。Spigot と Folia では動きません
- Java 21 以降
- メッセージは日本語と英語。プレイヤーのゲームの言語に合わせます
- サーバーのバージョンや人数などの統計を、匿名で [bStats](https://bstats.org) に送ります。止めるには `plugins/bStats/config.yml` で `enabled: false` にします

## ビルド

```bash
./gradlew build                     # build/libs に jar を作成し、単体テストを実行
./gradlew runServer                 # テスト用サーバー
scripts/e2e-test.sh 1.20.6 1.21.11  # 実サーバーとボットでテスト（Node.js が必要）
```

`BOUNDPACK_JAR=/path/to/BoundPack.jar` を指定すると、BoundPack との連携もテストします。

## ライセンス

[MIT](LICENSE)
