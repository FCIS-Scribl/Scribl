import 'package:flutter/material.dart';
import 'package:flutter/services.dart';

void main() => runApp(const ScriblFlutterApp());

class ScriblFlutterApp extends StatelessWidget {
  const ScriblFlutterApp({super.key});

  @override
  Widget build(BuildContext context) {
    return MaterialApp(
      title: 'Scribl Flutter Notes',
      theme: ThemeData(
        colorScheme: ColorScheme.fromSeed(seedColor: Colors.deepPurple),
        useMaterial3: true,
      ),
      home: const FlutterNotesScreen(),
    );
  }
}

class FlutterNotesScreen extends StatefulWidget {
  const FlutterNotesScreen({super.key});

  @override
  State<FlutterNotesScreen> createState() => _FlutterNotesScreenState();
}

class _FlutterNotesScreenState extends State<FlutterNotesScreen> {
  final List<String> _notes = [
    'Flutter Note 1: Review add-to-app integration',
    'Flutter Note 2: Test Flutter screen from Compose'
  ];
  final TextEditingController _controller = TextEditingController();

  void _addNote() {
    if (_controller.text.trim().isNotEmpty) {
      setState(() {
        _notes.add(_controller.text.trim());
        _controller.clear();
      });
    }
  }

  void _deleteNote(int index) {
    setState(() {
      _notes.removeAt(index);
    });
  }

  @override
  void dispose() {
    _controller.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(
        title: const Text('Scribl Flutter Notes'),
        backgroundColor: Theme.of(context).colorScheme.inversePrimary,
      ),
      body: Padding(
        padding: const EdgeInsets.all(16.0),
        child: Column(
          children: [
            // Prominent Return Button at the Top
            ElevatedButton.icon(
              onPressed: () => SystemNavigator.pop(),
              icon: const Icon(Icons.arrow_back),
              label: const Text('Return to Jetpack Compose'),
              style: ElevatedButton.styleFrom(
                backgroundColor: Colors.deepPurple,
                foregroundColor: Colors.white,
                minimumSize: const Size.fromHeight(48),
              ),
            ),
            const SizedBox(height: 16),
            Row(
              children: [
                Expanded(
                  child: TextField(
                    controller: _controller,
                    decoration: const InputDecoration(
                      labelText: 'Enter a new note',
                      border: OutlineInputBorder(),
                    ),
                    onSubmitted: (_) => _addNote(),
                  ),
                ),
                const SizedBox(width: 12),
                ElevatedButton(
                  onPressed: _addNote,
                  child: const Text('Add'),
                ),
              ],
            ),
            const SizedBox(height: 20),
            Expanded(
              child: _notes.isEmpty
                  ? const Center(child: Text('No notes yet. Add one above!'))
                  : ListView.builder(
                      itemCount: _notes.length,
                      itemBuilder: (context, index) {
                        return Card(
                          margin: const EdgeInsets.symmetric(vertical: 6),
                          elevation: 2,
                          child: ListTile(
                            title: Text(_notes[index]),
                            trailing: IconButton(
                              icon: const Icon(Icons.delete, color: Colors.red),
                              onPressed: () => _deleteNote(index),
                            ),
                          ),
                        );
                      },
                    ),
            ),
          ],
        ),
      ),
    );
  }
}
