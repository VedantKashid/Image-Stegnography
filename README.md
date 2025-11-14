# Image-Stegnography
A simple Java-based Image Steganography project using the Least Significant Bit (LSB) technique. The program hides a secret message inside an image and generates an output image with the encoded data.


This project demonstrates Image Steganography using the Least Significant Bit (LSB) encoding technique.
It allows you to hide text messages inside an image at the pixel level and save the modified (encoded) output image.

This is a command-line based implementation (no GUI).

🚀 Features

Hide text inside images using LSB

Encode any string message

Outputs a new image with hidden message

Works with PNG/JPG images

Simple and beginner-friendly Java code

Great for cybersecurity/forensics learning projects

🔧 How It Works

The program:

Loads an input image

Converts the message to bytes

Stores each message bit inside the least significant bit of pixel channels

Writes a new encoded image file

This method is visually undetectable but easy to implement in Java.

📂 Project Structure
ImageSteganography.java
input.png
output.png (generated)
README.md

▶️ How to Run
1. Compile
javac ImageSteganography.java

2. Run
java ImageSteganography

📌 Requirements

Java JDK 17+

Any PNG/JPG image

Command-line terminal

⚠️ Disclaimer

This project is for learning and demonstration only.
LSB steganography is not secure for real-world cryptographic protection.
