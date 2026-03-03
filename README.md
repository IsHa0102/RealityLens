# **RealityLens – Real‑Time Object Insight App**



RealityLens is an Android app that uses your camera to identify everyday objects in real time and **share** short, fun facts about them. It combines CameraX, ML Kit image labeling, Text‑to‑Speech, and an optional AI backend (Node.js + Ollama).



#### **Features**

* Live object recognition

&nbsp;  Uses ML Kit image labeling on top of CameraX preview.

&nbsp;  Shows the top label and a confidence score.

* Tap‑to‑identify interaction



&nbsp;  Camera runs continuously, but the user taps Identify        Object to “lock in” a label.             



   **Displays:**

&nbsp;  Looks like: <label> (<confidence>%)

&nbsp;  Fun fact: <short fact>

* Fun facts from JSON (offline)

&nbsp;  Fun facts for common objects are stored in  app/src/main/assets/funfacts.json.

&nbsp;   Easy to extend by editing a single JSON file.

* Optional AI‑generated facts (local open‑source model)

A small Node.js backend calls a local LLM via Ollama.

Endpoint: GET /funfact?label=... returns one fun sentence about the object.



* Confidence indicator

Horizontal bar and text showing confidence percentage for each identification.

* Voice read‑out (accessibility)

Android Text‑to‑Speech reads the label and fun fact aloud.

Toggleable via a “Read out loud” checkbox in the UI.

* History screen

Saves each identification with label, confidence, fun fact, timestamp, and a captured frame.

Separate History screen lists recent identifications for the current session.



#### **Tech Stack**



* Android app

Kotlin, Android SDK

CameraX (camera-camera2, camera-lifecycle, camera-view)

ML Kit Image Labeling (com.google.mlkit:image-labeling)

Text‑to‑Speech (Android TTS API)

JSON assets (funfacts.json)



* Optional backend



Node.js, Express, CORS

Ollama (running locally) with an open‑source model (e.g. llama3)



#### **Project Structure (key parts):-**



* app/src/main/java/com/example/realitylens/MainActivity.kt



CameraX preview, ML Kit analyzer, tap‑to‑identify logic, confidence bar, TTS, screenshot capture, history recording, JSON fun‑fact lookup.



* app/src/main/java/com/example/realitylens/HistoryActivity.kt



Simple list view that shows recent identifications.



* app/src/main/java/com/example/realitylens/HistoryStore.kt



In‑memory store for history entries.



* app/src/main/res/layout/activity\_main.xml



UI with camera preview, info panel, confidence bar, Identify/History buttons, and “Read out loud” toggle.



* app/src/main/res/layout/activity\_history.xml



UI for the history list.



* app/src/main/assets/funfacts.json



Mapping from label → fun fact text.

* RealityLens-backend/index.js (optional)



Node.js API that calls Ollama to generate a fun fact for a given label.



#### **Running the Android App**



1. Open the project in Android Studio.



2\. Ensure you have:

Android SDK installed and a device/emulator set up.

Camera permission granted when the app starts.



3\. Run the app on:

A physical Android device (recommended for better camera + TTS), or

An emulator with camera and TTS support enabled.



4\. Point the camera at an object, wait a moment, and tap Identify Object:

The label, confidence, and fun fact will appear.

If “Read out loud” is checked, the app will speak the result.

The identification will appear in the History screen.



#### **Optional: Running the AI Backend with Ollama**



This is only needed if you want AI‑generated fun facts instead of (or in addition to) the static JSON ones.



Prerequisites:-



* Node.js installed
* Ollama installed and a model pulled (e.g. llama3)

ollama pull llama3



#### **Backend setup**



From RealityLens-backend folder:



npm install# or, if starting from scratch:# npm init -y# npm install express cors node-fetch@2



index.js (simplified):



const express = require('express');

const cors = require('cors');

const fetch = require('node-fetch');

const app =express();

app.use(cors());

app.use(express.json());

app.get('/funfact', async (req, res) => {  

const label = req.query.label || 'object';  

const prompt = `Give one short, fun, true fact about ${label}. 1–2 sentences, general audience, no unsafe content.`;  

try {    

const response = await fetch('http://localhost:11434/api/generate', {      

method: 'POST',     

&nbsp;headers: { 'Content-Type': 'application/json' },      body: JSON.stringify({    

&nbsp;   model: 'llama3',      

&nbsp;   prompt,       

&nbsp;   stream: false   

&nbsp;  })  

&nbsp; });   

const data = await response.json(); 

res.json({ fact: data.response || 'No response from model.' }); 

&nbsp;} catch (err) {  

&nbsp;  console.error(err);    

&nbsp;  res.status(500).json({ fact: 'Sorry, I could not fetch a fun fact right now.' }); 

&nbsp;}

});

const PORT = 3000;

app.listen(PORT, () => {  

console.log(`RealityLens backend with Ollama on http://localhost:${PORT}`);

});



Run:

ollama serve          # terminal 1

node index.js         # terminal 2



Test in browser:



* http://localhost:3000/funfact?label=glasses



From the Android emulator, you would call:



* http://10.0.2.2:3000/funfact?label=glasses



> Note: In the current version, the app is set up to use the local JSON fun‑facts; you can plug in the backend call where you build the fun‑fact string.



#### **Development Notes**



* Permissions

Camera: requested at runtime and declared in AndroidManifest.xml.

Internet: needed only if you call the backend.



* Why ML Kit image labeling?

Works fully on‑device, supports many everyday object categories, and is easy to integrate with CameraX.



* Why a JSON fun‑fact file?

Simple and editable without changing code; ideal for personal/portfolio projects.



#### **License**



This project is licensed under the MIT License – see the `LICENSE` file for details.

