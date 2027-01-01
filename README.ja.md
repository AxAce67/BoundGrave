<div align="center">

<img src=".github/icon.png" width="96" height="96" alt="">

# BoundGrave

死んだ場所にお墓を立て、アイテムと経験値を残す（Minecraft プラグイン、Paper / Purpur）

[![build](https://img.shields.io/github/actions/workflow/status/AxAce67/BoundGrave/ci.yml?branch=main&label=build)](https://github.com/AxAce67/BoundGrave/actions/workflows/ci.yml) [![release](https://img.shields.io/github/v/release/AxAce67/BoundGrave?include_prereleases&label=release)](https://github.com/AxAce67/BoundGrave/releases) [![license](https://img.shields.io/github/license/AxAce67/BoundGrave)](LICENSE)<br>
![Minecraft](https://img.shields.io/badge/Minecraft-1.20.6%E2%80%9326.3-62B47A) ![server](https://img.shields.io/badge/server-Paper%20%7C%20Purpur-1E88E5) ![Java](https://img.shields.io/badge/Java-21%2B-E76F00)

[English](README.md) | **日本語**

</div>

ダウンロード: [CraftShelf](https://shelf.aki.sh/p/boundgrave) · [GitHub Releases](https://github.com/AxAce67/BoundGrave/releases)

死んだ場所には、プレイヤーの頭がお墓として残ります。リスポーンしたら、コンパスを頼りにお墓まで戻り、右クリックで荷物と経験値を取り戻せます。

<img src=".github/images/ja/grave.jpg" width="100%" alt="お墓。中身と残り時間が上に出ます">

## できること

- 回収した防具は、装備欄が空いていれば自動で装備されます。持ちきれない分はお墓に残ります
- しゃがんで右クリックすると、取り出さずに中身を見られます。お墓を壊すと、中身がその場に落ちます
- 最初の 15 分は持ち主だけが開けられ、そのあとは誰でも開けられます。30 分で期限が切れ、中身が落ちます。どちらの時間も変えられます
- 爆発、ピストン、水や溶岩、モブでは壊れません。サーバーを再起動しても残ります。溶岩や水の中、奈落で死んだときは、近くの空いた場所に立ちます。WorldGuard などで本人が建築できない場所も、なるべく避けます
- `/graves` で、自分のお墓の場所、残り時間、中身の数を並べて見られます。右クリックすると、そのお墓を指すコンパスを受け取れます。生き返ったときにも受け取ります
- お墓へ移動できるようにもできます（初期設定はオフ）。待ち時間、続けて使えない時間、料金（レベルとお金）を決められます
- 権限を持つ人だけ、お墓が長く残る、無料で移動できる、などの差をつけられます。他のプレイヤーに倒されたときにお墓を作らない設定や、倒した人が開けられる設定もあります。管理者は、死んだときに持っていたものを見て、本人に返せます
- [BoundPack](https://github.com/AxAce67/BoundPack) を `on-death: drop` で使うと、バックパックの中身もお墓に入ります。[FeatherMap](https://github.com/AxAce67/FeatherMap) の地図にお墓を出すこともできます（初期設定はオフ）

## はじめ方

1. jar を `plugins/` に入れてサーバーを起動します。これだけで、誰かが死ぬとお墓が立ちます。
2. 時間などは `plugins/BoundGrave/config.yml` で変え、`/graves reload` で反映します。

keepInventory が有効なワールドでは、アイテムを落とさないので、お墓は立ちません。

### コンパスをなくしたら

1. `/graves` を開き、場所と残り時間を見て回収するお墓を選びます。
2. 一覧で右クリックすると、そのお墓を指すコンパスを受け取れます。最新のお墓なら `/graves compass` でも受け取れます。
3. 到着したら、しゃがんで右クリックすると中身を確認できます。立ったまま右クリックすると回収します。

![お墓の中身を確認し、防具を回収する](docs/images/recover-ja.gif)

### リスポーンしてから装備を取り戻すまで

リスポーンしたらコンパスを頼りにお墓へ戻ります。しゃがんで右クリックすると中身を確認でき、立って右クリックすると回収できます。空いていた装備欄にはチェストプレートが戻りました。

このお墓から戻ったのはアイテム 13 個と 56 XP。持ちきれない分はお墓に残るので、残り時間を見て荷物を整理し、もう一度右クリックしてください。

<details>
<summary>実演を見る　リスポーンしてから装備を取り戻すまで</summary>

![コンパスを頼りにお墓へ戻り、胸当てを着直す様子](docs/images/grave-ja.gif)

</details>

## コマンドと権限

| コマンド | 権限 | 内容 |
|---|---|---|
| `/graves` | `boundgrave.use` | 自分のお墓のメニュー。左クリックで移動（使えるとき）、右クリックでコンパス |
| `/graves list` | `boundgrave.use` | 同じ一覧をチャットに出す |
| `/graves compass [番号]` | `boundgrave.use` | お墓を指すコンパスを受け取る（番号を省くと一番新しいお墓） |
| `/graves tp [番号]` | `boundgrave.use` | 自分のお墓にテレポート（`teleport.enabled` のとき） |
| `/graves tp <プレイヤー> [番号]` | `boundgrave.admin` | 他のプレイヤーのお墓にテレポート |
| `/graves list <プレイヤー>` | `boundgrave.admin` | 他のプレイヤーのお墓 |
| `/graves deaths <プレイヤー>` | `boundgrave.admin` | 最近死んだときの持ち物 |
| `/graves restore <プレイヤー> <番号>` | `boundgrave.admin` | その持ち物と経験値を戻す（相手がオンラインのとき） |
| `/graves recover [UUID]` | `boundgrave.admin` | 未読込のワールドにある墓を一覧表示。墓のUUIDを指定するとオンラインの所有者に残りの品と経験値を返す |
| `/graves reload` | `boundgrave.admin` | 設定とメッセージを再読み込み |

一時的に読み込まれていないワールドも表示されます。廃止済みと確認してから回収してください。満杯のときは残りが墓に残ります。回収した分は墓からなくなるため、同じ死亡履歴から重ねて復元しないでください。

`boundgrave.use`（全員）があると、死んだときにお墓ができます。`boundgrave.admin`（OP）は、どのお墓でも開けたり壊したりできます。管理者の移動は無料で、待ち時間もありません。

## 設定

`plugins/BoundGrave/config.yml` にあります。ファイルの中に英語の説明も付いています。時間は `45s`、`30m`、`2h`、`1d`、`never` のように書きます。

| 項目 | 初期設定 | 内容 |
|---|---|---|
| `language` | `auto` | メッセージの言語。`auto` はプレイヤーのゲームの言語 |
| `update-check` | `true` | 新しい版が出たことを、管理者とコンソールに知らせる |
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
| `teleport.cost-money` | `0` | `/graves tp` で払うお金。Vault と経済プラグインが必要 |
| `teleport.wait` | `0s` | 移動するまでの待ち時間 |
| `teleport.cancel-on-move`、`teleport.cancel-on-damage` | `true` | 待っている間に動いたとき、ダメージを受けたときに中止するか |
| `teleport.cooldown` | `0s` | 次に移動できるまでの時間 |
| `pvp.on-death` | `grave` | 他のプレイヤーに倒されたとき。`drop` ならお墓を作らず、アイテムはその場に落ちる |
| `pvp.killer-can-open` | `false` | 倒した人が、待たずにお墓を開けられるようにする |
| `map.feathermap` | `false` | [FeatherMap](https://github.com/AxAce67/FeatherMap) の地図に、お墓の場所、持ち主の名前、中身の数、残り時間を出す。地図を開ける人全員に見える |
| `tiers` | なし | 権限を持つ人だけに使う値（下で説明） |

### 一部の人だけ値を変える

VIP などに違う値を使うには、`tiers` に好きな名前で書き、その人に権限 `boundgrave.tier.<名前>` を渡します。権限は LuckPerms などで渡してください。OP でも、渡さなければ付きません。

```yaml
tiers:
  vip:
    expire-after: 2h
    max-per-player: 10
    teleport:
      enabled: true
      cost-levels: 0
```

書けるのは `expire-after`、`public-after`、`max-per-player` と、`teleport` の中の項目です。書かなかった項目は、他の人と同じ値になります。2 つ以上の権限を持つ人には、先に書いたほうを使います。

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
- 新しい版があるかを、1 日 2 回 [CraftShelf](https://shelf.aki.sh) に問い合わせます。送るのは、このプラグインと Minecraft のバージョンだけです。止めるには `config.yml` で `update-check: false` にします

## ビルド

```bash
./gradlew build                     # build/libs に jar を作成し、単体テストを実行
./gradlew runServer                 # テスト用サーバー
scripts/e2e-test.sh 1.20.6 1.21.11  # 実サーバーとボットでテスト（Node.js が必要）
```

`BOUNDPACK_JAR=/path/to/BoundPack.jar` を指定すると、BoundPack との連携もテストします。`VAULT_JAR` と `BALLAST_JAR`（Ballast Economy）を指定すると、お金の支払いも、`FEATHERMAP_JAR` を指定すると、地図への表示もテストします。

## ライセンス

[MIT](LICENSE)
