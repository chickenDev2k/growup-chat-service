プロジェクト設計概要：Quarkusチャットサーバー
1. 概要
   1.1. コンセプト
   「Grow-up」プロジェクト内の、リアルタイムなオープンチャット機能に特化したマイクロサービス。WebSocketを利用して、クライアント（Flutter）との永続的な双方向通信を実現する。

1.2. システム内での役割
認証と主要なビジネスロジックを担うSpring Bootサーバーとは完全に分離されている。リアルタイム通信の負荷を専門に引き受けることで、システム全体のパフォーマンスとスケーラビリティを向上させる。

2. 認証の仕組み (最重要)
   2.1. 課題
   Quarkusチャットサーバーは、リクエストを受け取るたびにSpring Bootサーバーに問い合わせることなく、提示されたJWTが有効かどうかを自己完結的に、高速かつ安全に検証する必要がある。

2.2. 解決策：公開鍵認証 (RSA署名)
この課題を解決するため、**非対称鍵暗号（RSA）**を用いたJWTの署名・検証を行う。これはマイクロサービスにおける認証のベストプラクティスである。

秘密鍵 (Private Key) 🔑:

役割: JWTに署名（ハンコを押す）するためだけの鍵。

保管場所: Spring Bootサーバーのみが厳重に保管する。

公開鍵 (Public Key) 📜:

役割: 秘密鍵で押された署名が本物か検証（照合）するためだけの鍵。

保管場所: Quarkusサーバーにコピーを渡しておく。

2.3. 認証フロー
トークン発行: ユーザーがログインすると、Spring Bootは自身の秘密鍵を使ってJWTに署名し、クライアントに返す。

チャット接続: クライアントは、受け取ったJWTをWebSocketの接続URLに含めて、Quarkusサーバーに接続を試みる (ws://.../{token})。

トークン検証: Quarkusサーバーは、あらかじめ持っている公開鍵を使ってJWTを検証し、接続の可否を判断する。

3. 技術スタック
   カテゴリ

技術選定

フレームワーク

Quarkus

言語

Kotlin

リアルタイム通信

quarkus-websockets-server

認証

quarkus-smallrye-jwt

データベース操作

quarkus-hibernate-orm-panache-kotlin

JSON処理

quarkus-jackson + jackson-module-kotlin

4. API設計
   4.1. WebSocket API (/chat-socket/{token})
   リアルタイムなメッセージ送受信を行うメインのAPI。

クライアント → サーバー

{
"content": "こんにちは！"
}

サーバー → クライアント

{
"messageId": "uuid-...",
"senderId": "uuid-...",
"senderName": "田中 太郎",
"avatarUrl": "https://...",
"content": "こんにちは！",
"timestamp": "2025-09-20T10:00:00Z"
}

4.2. REST API (/chats)
チャット画面を最初に開いたときに、過去の履歴をまとめて取得するためのAPI。

機能

メソッド & エンドポイント

認証

レスポンス (JSON)

履歴取得

GET /chats

JWT必須

200 OK [ { message1 }, { message2 }, ... ]

5. ディレクトリ構成
   Panache Repositoryパターンと、関心事の分離に基づいた構成。

src/main/kotlin/jp/newbie/
├── config                  # アプリケーション全体の設定 (Jacksonなど)
├── data
│   ├── dto                 # APIの入出力用データクラス
│   ├── entity              # DBテーブル定義
│   └── repository          # データアクセス (Panache)
├── resource                # REST APIのエンドポイント
├── service                 # ビジネスロジック
└── websocket               # WebSocketのエンドポイント

6. 技術的な課題と最終的な解決策
   6.1. 課題：IOスレッドからのJTAトランザクションエラー
   QuarkusのWebSocket (@OnMessage) は、デフォルトで高速なIOスレッドで実行される。しかし、JPAのデータベース操作（トランザクション）は、時間のかかる処理であるためWorkerスレッドで実行する必要がある。IOスレッドから直接DB操作を呼び出すと、Cannot start a JTA transaction from the IO threadというエラーが発生する。

6.2. 最終的な解決策：Mutinyによる処理のオフロード
この問題を解決するためのQuarkusにおける正しい方法は、リアクティブライブラリであるMutinyを使用して、データベースへの保存処理を明示的にWorkerスレッドにオフロード（委譲）することである。

ChatSocket.ktの@OnMessageメソッド (抜粋)

    import io.smallrye.mutiny.Uni
    import io.smallrye.mutiny.infrastructure.Infrastructure
    
    // ...

    @OnMessage
    fun onMessage(message: String, session: Session) {
        val senderId = sessions[session] ?: return

        // 時間のかかるDB処理を、Mutinyを使ってWorkerスレッドにオフロードする
        Uni.createFrom().item {
            val inboundMessage = objectMapper.readValue(message, InboundMessage::class.java)

            // TODO: ユーザー情報をSpring Bootから取得
            val senderName = "取得したユーザー名"
            val avatarUrl = "取得したアバターURL"

            // ChatServiceを呼び出してDBに保存
            chatService.saveNewMessage(senderId, senderName, avatarUrl, inboundMessage.content)
        }
        .runSubscriptionOn(Infrastructure.getDefaultWorkerPool()) // Workerスレッドで実行するよう指示
        .subscribe().with(
            { savedMessage -> // 成功した場合
                // ブロードキャスト処理
                val outboundMessage = OutboundMessage(...)
                broadcast(objectMapper.writeValueAsString(outboundMessage))
            },
            { failure -> // 失敗した場合
                System.err.println("Error processing message: ${failure.message}")
            }
        )
    }
