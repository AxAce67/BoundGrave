<div align="center">

<img src=".github/icon.png" width="96" height="96" alt="">

# BoundGrave

プレイヤーが死んだ場所に、アイテムと経験値を残しておく Minecraft サーバー（Paper / Purpur）用のお墓プラグイン

[![build](https://img.shields.io/github/actions/workflow/status/AxAce67/BoundGrave/ci.yml?branch=main&label=build)](https://github.com/AxAce67/BoundGrave/actions/workflows/ci.yml) [![license](https://img.shields.io/github/license/AxAce67/BoundGrave)](LICENSE)<br>
![Minecraft](https://img.shields.io/badge/Minecraft-1.20.6%E2%80%9326.3-62B47A) ![server](https://img.shields.io/badge/server-Paper%20%7C%20Purpur-1E88E5) ![Java](https://img.shields.io/badge/Java-21%2B-E76F00)

[English](README.md) | **日本語**

</div>

プレイヤーが死ぬと、その場所にプレイヤーの頭が置かれ、上に文字が表示されます。アイテムと経験値は、
地面に散らばる代わりにお墓に入ります。

- お墓を**右クリック**すると、全部が戻ってきます。防具は、空いていればそのまま装備されます。
  インベントリに入りきらない分は、お墓に残ります。
- **しゃがんで右クリック**すると、取り出さずに中身だけを見られます。
- お墓を**壊す**と、中身がその場に落ちます。
- 最初は持ち主だけが開けます。`public-after` の時間がたつと、誰でも開けるようになります。
- 爆発、ピストン、水や溶岩の流れ、モブで壊れません。
- 空いている場所に置きます（溶岩や水の中なら上に、壁の中なら横に、奈落に落ちたなら地面の上に）。
  WorldGuard や GriefPrevention などの保護プラグインで、そのプレイヤーが建築できない場所は、近くに別の場所があれば避けます。
- 指定したアイテムはお墓に入れません。お墓のブロックは、頭以外の好きなブロックにもできます。
- 管理者向けの**死亡記録**: `/graves deaths <プレイヤー>` で死んだときの持ち物を確認し、`/graves restore` で戻せます。
- `expire-after` の時間がたつと期限切れになり、中身をその場に落とすか、消します。
- 生き返ると、お墓を指す**コンパス**を受け取ります。右クリックで、座標・距離・残り時間を表示します。
  お墓がなくなると、コンパスも消えます。
- `/graves tp` で、経験値レベルを払ってお墓にテレポートできます（標準はオフ。管理者はいつでも可）。
- サーバーを再起動しても残ります。`/graves` で、自分のお墓の座標と残り時間を確認できます。
- ワールドごとに、お墓を作らないようにできます。
- [BoundPack](https://github.com/AxAce67/BoundPack) を `on-death: drop` で使っていると、バックパックの中身もお墓に入ります。
- メッセージは日本語と英語。プレイヤーのゲームの言語に合わせて自動で切り替え

## 動作環境

- Paper 1.20.6〜26.x（Purpur などのフォークも可）。Spigot と Folia には対応していません。
- Java 21 以降

## コマンド

| コマンド | 権限 | |
|---|---|---|
| `/graves` | `boundgrave.use` | 自分のお墓の座標と残り時間 |
| `/graves compass [番号]` | `boundgrave.use` | お墓を指すコンパスを受け取る（標準は一番新しいお墓） |
| `/graves tp [番号]` | `boundgrave.use` | 自分のお墓にテレポート（`teleport.enabled` のとき。レベルを消費） |
| `/graves tp <プレイヤー> [番号]` | `boundgrave.admin` | 他のプレイヤーのお墓にテレポート |
| `/graves list <プレイヤー>` | `boundgrave.admin` | 他のプレイヤーのお墓 |
| `/graves deaths <プレイヤー>` | `boundgrave.admin` | 最近死んだときの持ち物 |
| `/graves restore <プレイヤー> <番号>` | `boundgrave.admin` | その持ち物と経験値を戻す（相手がオンラインのとき） |
| `/graves reload` | `boundgrave.admin` | 設定とメッセージを再読み込み |

`boundgrave.use`（全員）があると、死んだときにお墓ができます。`boundgrave.admin`（OP）は、どのお墓でも開けたり壊したりできます。

## 設定

設定項目は [config.yml](src/main/resources/config.yml) を参照してください。

| 項目 | 内容 |
|---|---|
| `grave.expire-after` | お墓が残る時間（例: `45s`、`30m`、`2h`、`1d`、`never`） |
| `grave.on-expire` | 期限切れのとき、`drop`（その場に落とす）か `delete`（消す） |
| `grave.public-after` | 誰でも開けるようになるまでの時間。`never` で持ち主（と管理者）だけ |
| `grave.max-per-player` | 1人あたりの最大数。超えると古いものから期限切れになる（0 で無制限） |
| `grave.xp` | 経験値の扱い。`dropped`（Minecraft が落とす分）、`all`（全部）、`none`（入れない） |
| `grave.search-radius` | 死んだ場所に置けないとき、空いている場所を探す範囲（ブロック数） |
| `grave.hologram` | お墓の上の文字。`{player}`、`{items}`、`{xp}`、`{time}` が使えます |
| `grave.keep-leftovers` | 入りきらないアイテムをお墓に残す（`false` で足元に落とす） |
| `grave.disabled-worlds` | お墓を作らないワールド（例: `[minigame]`） |
| `grave.ignored-items` | お墓に入れないアイテム（例: `[TOTEM_OF_UNDYING]`） |
| `grave.respect-protection` | 保護プラグインで建築できない場所を避ける |
| `grave.block` | お墓のブロック（標準は `PLAYER_HEAD`） |
| `death-log.keep` | 1人あたりの死亡記録の数（0 で記録しない） |
| `compass.enabled` / `compass.on-respawn` | お墓のコンパスを使う / 生き返ったときに渡す |
| `teleport.enabled` / `teleport.cost-levels` | `/graves tp` を使えるようにする / 消費するレベル |

keepInventory が有効なときは、お墓は作りません。メッセージを変えたいときは、
`plugins/BoundGrave/lang/messages_ja.properties` を作り、変えたいキーだけを書いてください。

## アイテムを失わないしくみ

- お墓は、死んだときのドロップからアイテムを取り出す**前に** `plugins/BoundGrave/graves/` に保存します。
  保存に失敗したときは、アイテムは普通にその場に落ちます。
- 死んだ直後に、空になったインベントリを保存します。お墓を回収したときは、プレイヤーを保存してからお墓のファイルを
  消します。そのため、サーバーが落ちても、アイテムが両方に残ったり、どちらからも消えたりしません。
- お墓を作ったあとにワールドが保存されていなかった場合も、その場所が読み込まれたときに頭を置き直します。

CI では、変更のたびに、実際のサーバーとボットで次のことを確かめています。お墓の作成、保護、回収、壊したとき、
再起動、誰でも開けるようになる動き、期限切れ、BoundPack の中身。

## ビルド

```bash
./gradlew build                     # build/libs に jar を作成し、単体テストを実行
./gradlew runServer                 # テスト用サーバー
scripts/e2e-test.sh 1.20.6 1.21.11  # 実サーバーとボットでテスト（Node.js が必要）
```

`BOUNDPACK_JAR=/path/to/BoundPack.jar` を指定すると、BoundPack との連携もテストします。

## ライセンス

[MIT](LICENSE)
