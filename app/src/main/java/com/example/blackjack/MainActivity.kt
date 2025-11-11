package com.example.blackjack

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Color
import android.os.Bundle
import android.widget.*
import androidx.activity.ComponentActivity
import kotlin.random.Random

class MainActivity : ComponentActivity() {

    private lateinit var dealerZone: LinearLayout
    private lateinit var playerZone: LinearLayout
    private lateinit var dealerNumberTV: TextView
    private lateinit var playerNumberTV: TextView
    private lateinit var moneyTV: TextView
    private lateinit var betET: EditText
    private lateinit var cardButton: Button
    private lateinit var standButton: Button

    private var playerMoney = 500
    private var currentBet = 0
    private var playerScore = 0
    private var dealerScore = 0
    private val playerCards = mutableListOf<Card>()
    private val dealerCards = mutableListOf<Card>()
    private var gameInProgress = false
    private var playerTurnFinished = false

    enum class Suit { HEARTS, DIAMONDS, CLUBS, SPADES }

    data class Card(val value: String, val suit: Suit) {
        fun getNumericValue(): Int {
            return when (value) {
                "A" -> 11
                "J", "Q", "K" -> 10
                else -> value.toInt()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.mainlayout)

        initializeViews()
        setupListeners()
        updateMoneyDisplay()
    }

    private fun initializeViews() {
        dealerZone = findViewById(R.id.DealerZone)
        playerZone = findViewById(R.id.PlayerZone)
        dealerNumberTV = findViewById(R.id.DealerNumber)
        playerNumberTV = findViewById(R.id.PlayerNumber)
        moneyTV = findViewById(R.id.Money)
        betET = findViewById(R.id.Bet)
        cardButton = findViewById(R.id.CardButton)
        standButton = findViewById(R.id.StandButton)

        standButton.isEnabled = false
    }

    private fun setupListeners() {
        cardButton.setOnClickListener {
            if (!gameInProgress) {
                startNewGame()
            } else if (!playerTurnFinished) {
                playerHit()
            }
        }

        standButton.setOnClickListener {
            if (gameInProgress && !playerTurnFinished) {
                playerStand()
            }
        }
    }

    private fun startNewGame() {
        val betText = betET.text.toString()
        if (betText.isEmpty() || betText.toIntOrNull() == null) {
            Toast.makeText(this, "Introduce una apuesta válida", Toast.LENGTH_SHORT).show()
            return
        }

        currentBet = betText.toInt()

        if (currentBet <= 0) {
            Toast.makeText(this, "La apuesta debe ser mayor que 0", Toast.LENGTH_SHORT).show()
            return
        }

        if (currentBet > playerMoney) {
            Toast.makeText(this, "No tienes suficiente dinero", Toast.LENGTH_SHORT).show()
            return
        }

        gameInProgress = true
        playerTurnFinished = false
        playerCards.clear()
        dealerCards.clear()
        dealerZone.removeAllViews()
        playerZone.removeAllViews()

        standButton.isEnabled = true
        betET.isEnabled = false

        dealCard(isPlayer = true)
        dealCard(isPlayer = false)
        dealCard(isPlayer = true)
        dealCard(isPlayer = false, hidden = true)

        updateScores()

        if (playerScore == 21 && playerCards.size == 2) {
            Toast.makeText(this, "¡BLACKJACK!", Toast.LENGTH_LONG).show()
            playerTurnFinished = true
            dealerTurn()
        }
    }

    private fun dealCard(isPlayer: Boolean, hidden: Boolean = false) {
        val card = generateRandomCard()

        if (isPlayer) {
            playerCards.add(card)
            addCardToLayout(playerZone, card, hidden)
        } else {
            dealerCards.add(card)
            addCardToLayout(dealerZone, card, hidden)
        }
    }

    private fun generateRandomCard(): Card {
        val values = listOf("2", "3", "4", "5", "6", "7", "8", "9", "10", "J", "Q", "K", "A")
        val suits = Suit.values()

        val randomValue = values[Random.nextInt(values.size)]
        val randomSuit = suits[Random.nextInt(suits.size)]

        return Card(randomValue, randomSuit)
    }

    private fun addCardToLayout(layout: LinearLayout, card: Card, hidden: Boolean) {
        val cardImage = createCardImage(card, hidden)
        val imageView = ImageView(this)

        val params = LinearLayout.LayoutParams(
            120,
            150
        )
        params.setMargins(5, 0, 5, 0)
        imageView.layoutParams = params
        imageView.setImageBitmap(cardImage)

        layout.addView(imageView)
    }

    private fun createCardImage(card: Card, hidden: Boolean): Bitmap {
        if (hidden) {
            return BitmapFactory.decodeResource(resources, R.drawable.back)
        }

        val frontCard = BitmapFactory.decodeResource(resources, R.drawable.front)

        val suitDrawable = when (card.suit) {
            Suit.HEARTS -> R.drawable.hearts
            Suit.DIAMONDS -> R.drawable.diamond
            Suit.CLUBS -> R.drawable.clubs
            Suit.SPADES -> R.drawable.spades
        }
        val suitBitmap = BitmapFactory.decodeResource(resources, suitDrawable)

        return combineCardImages(frontCard, suitBitmap, card.value)
    }

    private fun combineCardImages(backgroundImage: Bitmap, suitImage: Bitmap, value: String): Bitmap {
        val config = backgroundImage.config ?: Bitmap.Config.ARGB_8888
        val overlay = Bitmap.createBitmap(backgroundImage.width, backgroundImage.height, config)
        val canvas = Canvas(overlay)

        canvas.drawBitmap(backgroundImage, Matrix(), null)

        val suitLeft = (backgroundImage.width - suitImage.width) / 2
        val suitTop = (backgroundImage.height - suitImage.height) / 2
        canvas.drawBitmap(suitImage, suitLeft.toFloat(), suitTop.toFloat(), null)

        val paint = Paint().apply {
            color = Color.BLACK
            textSize = 60f
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
            isFakeBoldText = true
        }

        val textX = backgroundImage.width * 0.50f
        val textY = backgroundImage.height * 0.40f
        canvas.drawText(value, textX, textY, paint)

        canvas.save()
        canvas.rotate(180f, backgroundImage.width / 2f, backgroundImage.height / 2f)
        canvas.drawText(value, textX, textY, paint)
        canvas.restore()

        return overlay
    }

    private fun updateScores() {
        playerScore = calculateScore(playerCards)

        if (!playerTurnFinished && dealerCards.size > 0) {
            dealerScore = dealerCards[0].getNumericValue()
        } else {
            dealerScore = calculateScore(dealerCards)
        }

        playerNumberTV.text = playerScore.toString()
        dealerNumberTV.text = dealerScore.toString()
    }

    private fun calculateScore(cards: List<Card>): Int {
        var score = 0
        var aces = 0

        for (card in cards) {
            if (card.value == "A") {
                aces++
                score += 11
            } else {
                score += card.getNumericValue()
            }
        }

        while (score > 21 && aces > 0) {
            score -= 10
            aces--
        }

        return score
    }

    private fun playerHit() {
        dealCard(isPlayer = true)
        updateScores()

        if (playerScore > 21) {
            playerTurnFinished = true
            endGame(playerWins = false, message = "¡Te has pasado! Pierdes $currentBet€")
        } else if (playerScore == 21) {
            playerStand()
        }
    }

    private fun playerStand() {
        playerTurnFinished = true
        dealerTurn()
    }

    private fun dealerTurn() {
        dealerZone.removeAllViews()
        for (card in dealerCards) {
            addCardToLayout(dealerZone, card, hidden = false)
        }
        updateScores()

        while (dealerScore <= 16) {
            dealCard(isPlayer = false)
            updateScores()
        }

        determineWinner()
    }

    private fun determineWinner() {
        val isBlackjack = playerScore == 21 && playerCards.size == 2

        when {
            dealerScore > 21 -> {
                if (isBlackjack) {
                    val winnings = (currentBet * 1.5).toInt()
                    endGame(playerWins = true, message = "¡BLACKJACK! Ganas ${winnings}€")
                } else {
                    endGame(playerWins = true, message = "¡El dealer se pasó! Ganas $currentBet€")
                }
            }
            playerScore > dealerScore -> {
                if (isBlackjack) {
                    val winnings = (currentBet * 1.5).toInt()
                    endGame(playerWins = true, message = "¡BLACKJACK! Ganas ${winnings}€")
                } else {
                    endGame(playerWins = true, message = "¡Ganaste! Ganas $currentBet€")
                }
            }
            playerScore == dealerScore -> {
                endGame(playerWins = null, message = "¡Empate! Recuperas tu apuesta")
            }
            else -> {
                endGame(playerWins = false, message = "El dealer gana. Pierdes $currentBet€")
            }
        }
    }

    private fun endGame(playerWins: Boolean?, message: String) {
        when (playerWins) {
            true -> {
                if (playerScore == 21 && playerCards.size == 2 && dealerScore != 21) {
                    playerMoney += (currentBet * 1.5).toInt()
                } else {
                    playerMoney += currentBet
                }
            }
            false -> playerMoney -= currentBet
            null -> {}
        }

        updateMoneyDisplay()
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()

        gameInProgress = false
        standButton.isEnabled = false
        betET.isEnabled = true
        betET.setText("0")

        if (playerMoney <= 0) {
            Toast.makeText(this, "¡Te has quedado sin dinero! Game Over", Toast.LENGTH_LONG).show()
            playerMoney = 500
            updateMoneyDisplay()
        }
    }

    private fun updateMoneyDisplay() {
        moneyTV.text = playerMoney.toString()
    }
}