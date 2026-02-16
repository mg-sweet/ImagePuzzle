package com.sweet.imagepuzzle

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.widget.Button
import android.widget.GridLayout
import android.widget.ImageView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import java.util.*
import kotlin.collections.ArrayList

class MainActivity : AppCompatActivity() {

    private lateinit var gridLayout: GridLayout
    private lateinit var btnSelectImage: Button
    private lateinit var btnShuffle: Button
    private lateinit var previewImage: ImageView

    private var originalBitmap: Bitmap? = null
    private var puzzlePieces = ArrayList<PuzzlePiece>()
    private var emptyPosition = 0
    private val gridSize = 3 // 3x3 grid

    companion object {
        private const val PICK_IMAGE = 1
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        initViews()
        setupClickListeners()
    }

    private fun initViews() {
        gridLayout = findViewById(R.id.gridLayout)
        btnSelectImage = findViewById(R.id.btnSelectImage)
        btnShuffle = findViewById(R.id.btnShuffle)
        previewImage = findViewById(R.id.previewImage)

        gridLayout.columnCount = gridSize
        gridLayout.rowCount = gridSize
    }

    private fun setupClickListeners() {
        btnSelectImage.setOnClickListener {
            selectImageFromGallery()
        }

        btnShuffle.setOnClickListener {
            if (originalBitmap != null) {
                shufflePuzzle()
            } else {
                Toast.makeText(this, "ပုံကိုအရင်ရွေးပါ!", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun selectImageFromGallery() {
        val intent = Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
        startActivityForResult(intent, PICK_IMAGE)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode == PICK_IMAGE && resultCode == RESULT_OK && data != null) {
            val imageUri: Uri? = data.data
            try {
                val bitmap = MediaStore.Images.Media.getBitmap(contentResolver, imageUri)
                originalBitmap = bitmap
                previewImage.setImageBitmap(bitmap)
                createPuzzle(bitmap)
            } catch (e: Exception) {
                Toast.makeText(this, "ပုံ ထည့်သွင်းမှု မအောင်မြင်ပါ", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun createPuzzle(bitmap: Bitmap) {
        gridLayout.removeAllViews()
        puzzlePieces.clear()

        val scaledBitmap = Bitmap.createScaledBitmap(bitmap, 900, 900, true)
        val pieceWidth = scaledBitmap.width / gridSize
        val pieceHeight = scaledBitmap.height / gridSize

        var position = 0
        for (row in 0 until gridSize) {
            for (col in 0 until gridSize) {
                if (row == gridSize - 1 && col == gridSize - 1) {
                    // Empty piece
                    val emptyPiece = PuzzlePiece(null, position, position)
                    puzzlePieces.add(emptyPiece)
                    emptyPosition = position

                    val imageView = ImageView(this)
                    imageView.layoutParams = GridLayout.LayoutParams().apply {
                        width = 300
                        height = 300
                        setMargins(2, 2, 2, 2)
                    }
                    imageView.setBackgroundColor(0xFF424242.toInt())
                    imageView.tag = position
                    gridLayout.addView(imageView)
                } else {
                    val pieceBitmap = Bitmap.createBitmap(
                        scaledBitmap,
                        col * pieceWidth,
                        row * pieceHeight,
                        pieceWidth,
                        pieceHeight
                    )

                    val piece = PuzzlePiece(pieceBitmap, position, position)
                    puzzlePieces.add(piece)

                    val imageView = ImageView(this)
                    imageView.layoutParams = GridLayout.LayoutParams().apply {
                        width = 300
                        height = 300
                        setMargins(2, 2, 2, 2)
                    }
                    imageView.setImageBitmap(pieceBitmap)
                    imageView.scaleType = ImageView.ScaleType.FIT_XY
                    imageView.tag = position
                    imageView.setOnClickListener { onPieceClick(it as ImageView) }

                    gridLayout.addView(imageView)
                }
                position++
            }
        }
    }

    private fun shufflePuzzle() {
        val random = Random()
        for (i in 0 until 100) {
            val validMoves = getValidMoves()
            if (validMoves.isNotEmpty()) {
                val randomMove = validMoves[random.nextInt(validMoves.size)]
                swapPieces(emptyPosition, randomMove)
            }
        }
        updateGrid()
    }

    private fun getValidMoves(): List<Int> {
        val moves = mutableListOf<Int>()
        val row = emptyPosition / gridSize
        val col = emptyPosition % gridSize

        // Top
        if (row > 0) moves.add(emptyPosition - gridSize)
        // Bottom
        if (row < gridSize - 1) moves.add(emptyPosition + gridSize)
        // Left
        if (col > 0) moves.add(emptyPosition - 1)
        // Right
        if (col < gridSize - 1) moves.add(emptyPosition + 1)

        return moves
    }

    private fun onPieceClick(imageView: ImageView) {
        val clickedPosition = imageView.tag as Int

        if (isValidMove(clickedPosition)) {
            swapPieces(emptyPosition, clickedPosition)
            updateGrid()

            if (isPuzzleSolved()) {
                showWinDialog()
            }
        }
    }

    private fun isValidMove(position: Int): Boolean {
        return getValidMoves().contains(position)
    }

    private fun swapPieces(pos1: Int, pos2: Int) {
        val temp = puzzlePieces[pos1]
        puzzlePieces[pos1] = puzzlePieces[pos2]
        puzzlePieces[pos2] = temp

        puzzlePieces[pos1].currentPosition = pos1
        puzzlePieces[pos2].currentPosition = pos2

        emptyPosition = pos2
    }

    private fun updateGrid() {
        gridLayout.removeAllViews()

        for (i in 0 until puzzlePieces.size) {
            val piece = puzzlePieces[i]
            val imageView = ImageView(this)
            imageView.layoutParams = GridLayout.LayoutParams().apply {
                width = 300
                height = 300
                setMargins(2, 2, 2, 2)
            }

            if (piece.bitmap != null) {
                imageView.setImageBitmap(piece.bitmap)
                imageView.scaleType = ImageView.ScaleType.FIT_XY
                imageView.setOnClickListener { onPieceClick(it as ImageView) }
            } else {
                imageView.setBackgroundColor(0xFF424242.toInt())
            }

            imageView.tag = i
            gridLayout.addView(imageView)
        }
    }

    private fun isPuzzleSolved(): Boolean {
        for (piece in puzzlePieces) {
            if (piece.originalPosition != piece.currentPosition) {
                return false
            }
        }
        return true
    }

    private fun showWinDialog() {
        AlertDialog.Builder(this)
            .setTitle("🎉 ဂုဏ်ယူပါတယ်!")
            .setMessage("Puzzle ပြီးအောင် ဖြေနိုင်ပါပြီ!")
            .setPositiveButton("ထပ်ကစားမယ်") { _, _ ->
                shufflePuzzle()
            }
            .setNegativeButton("ပုံအသစ်ရွေးမယ်") { _, _ ->
                selectImageFromGallery()
            }
            .setCancelable(false)
            .show()
    }

    data class PuzzlePiece(
        val bitmap: Bitmap?,
        val originalPosition: Int,
        var currentPosition: Int
    )
}
